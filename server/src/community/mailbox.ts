import { toBase64Url } from "../lib/bytes";
import { HttpError, json } from "../lib/http";
import {
  ACK_MAX_IDS,
  MAILBOX_COMMUNITY_MAX_MESSAGES,
  MAILBOX_MAX_MESSAGES,
  MAILBOX_MESSAGES_PER_MINUTE,
  MAILBOX_PAGE_SIZE,
  MESSAGE_MAX_BYTES,
} from "../lib/limits";
import { bytesField, optionalFlag, parseObject } from "../lib/validate";
import { holdsDeliveryToken } from "./auth";
import type { Call, Guest } from "./call";
import { scheduleCleanup } from "./cleanup";
import { isListening } from "./live";
import { wake } from "./wake";

// Fixed one-minute windows, kept in SQLite so the count survives eviction.
function countAgainstRateLimit(sql: SqlStorage, recipient: string): void {
  const minute = Math.floor(Date.now() / 60_000);
  const { sent } = sql
    .exec<{ sent: number }>(
      `INSERT INTO mailbox_rate (recipient, minute, sent) VALUES (?, ?, 1)
       ON CONFLICT (recipient) DO UPDATE SET
         sent = CASE WHEN minute = excluded.minute THEN sent + 1 ELSE 1 END,
         minute = excluded.minute
       RETURNING sent`,
      recipient,
      minute,
    )
    .one();
  if (sent > MAILBOX_MESSAGES_PER_MINUTE) {
    throw new HttpError(429, `a mailbox accepts at most ${MAILBOX_MESSAGES_PER_MINUTE} messages a minute`);
  }
}

function countMessages(sql: SqlStorage, where: string, ...values: string[]): number {
  return sql.exec<{ total: number }>(`SELECT count(*) AS total FROM messages ${where}`, ...values).one().total;
}

// The sender is sealed, so the quota is on what the message is aimed at: one mailbox, and
// all of them together. A flood fills the target's mailbox and nobody else's.
function requireRoomInMailbox(sql: SqlStorage, recipient: string): void {
  if (countMessages(sql, "WHERE recipient = ?", recipient) >= MAILBOX_MAX_MESSAGES) {
    throw new HttpError(429, "this mailbox is full until its owner collects the messages");
  }
  if (countMessages(sql, "") >= MAILBOX_COMMUNITY_MAX_MESSAGES) {
    throw new HttpError(429, "the community's mailboxes are full until messages are collected");
  }
}

function pushAddressOf(sql: SqlStorage, recipient: string): string | null {
  const rows = sql.exec<{ push_address: string | null }>("SELECT push_address FROM members WHERE public_key = ?", recipient).toArray();
  return rows[0]?.push_address ?? null;
}

export async function deliver(call: Call): Promise<Response> {
  const recipient = call.params.key;
  // The same answer for a wrong token and an unknown member, so the
  // response does not say who belongs to the community.
  if (!(await holdsDeliveryToken(call, recipient))) {
    throw new HttpError(403, "delivery token is missing or wrong");
  }
  return await storeMessage(call, recipient);
}

// A guest has no recipient to name: its pass allows one, its member.
export async function deliverFromGuest(call: Call, guest: Guest): Promise<Response> {
  return await storeMessage(call, guest.memberKey);
}

async function storeMessage(call: Call, recipient: string): Promise<Response> {
  const body = parseObject(call.body);
  const message = bytesField(body, "message", MESSAGE_MAX_BYTES);
  // The sender says whether the message needs the phone awake: a chat message or a call
  // does, a read mark or a vote does not. An app that does not send the field always wakes.
  // An urgent message, such as a new call, wakes it without waiting for the gap between
  // wake-ups, and even while a WebSocket is open.
  const wakesRecipient = optionalFlag(body, "wake") ?? true;
  const urgent = optionalFlag(body, "urgent") ?? false;
  requireRoomInMailbox(call.sql, recipient);
  countAgainstRateLimit(call.sql, recipient);

  const receivedAt = Date.now();
  const { id } = call.sql
    .exec<{ id: number }>("INSERT INTO messages (recipient, body, received_at) VALUES (?, ?, ?) RETURNING id", recipient, message.buffer, receivedAt)
    .one();
  await scheduleCleanup(call.state);

  const sockets = call.state.getWebSockets(recipient);
  if (sockets.length > 0) {
    const notice = JSON.stringify({ id, message: toBase64Url(message), receivedAt });
    for (const socket of sockets) {
      socket.send(notice);
    }
  }
  const listening = sockets.some((socket) => isListening(call.state, socket));
  if (!wakesRecipient || (listening && !urgent)) {
    return json({ id }, 201);
  }
  const pushAddress = pushAddressOf(call.sql, recipient);
  if (pushAddress) {
    await wake(call.env, pushAddress, urgent);
  }
  return json({ id }, 201);
}

// Whoever owns the mailbox: a member or a guest.
interface MailboxOwner {
  publicKey: string;
}

export function listMessages(call: Call, owner: MailboxOwner): Response {
  const rows = call.sql
    .exec<{ id: number; body: ArrayBuffer; received_at: number }>(
      "SELECT id, body, received_at FROM messages WHERE recipient = ? ORDER BY id LIMIT ?",
      owner.publicKey,
      MAILBOX_PAGE_SIZE,
    )
    .toArray();
  const messages = rows.map((row) => ({ id: row.id, message: toBase64Url(new Uint8Array(row.body)), receivedAt: row.received_at }));
  return json({ messages });
}

export function acknowledge(call: Call, owner: MailboxOwner): Response {
  const ids = parseObject(call.body).ids;
  if (!Array.isArray(ids) || ids.length === 0 || ids.length > ACK_MAX_IDS || !ids.every(Number.isSafeInteger)) {
    throw new HttpError(400, `ids must be a list of 1 to ${ACK_MAX_IDS} message ids`);
  }
  let deleted = 0;
  for (const id of ids) {
    deleted += call.sql.exec("DELETE FROM messages WHERE recipient = ? AND id = ? RETURNING id", owner.publicKey, id).toArray().length;
  }
  return json({ deleted });
}
