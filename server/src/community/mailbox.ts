import { toBase64Url } from "../lib/bytes";
import { HttpError, json } from "../lib/http";
import { ACK_MAX_IDS, MAILBOX_MESSAGES_PER_MINUTE, MAILBOX_PAGE_SIZE, MESSAGE_MAX_BYTES } from "../lib/limits";
import { bytesField, parseObject } from "../lib/validate";
import { holdsDeliveryToken } from "./auth";
import type { Call, Member } from "./call";
import { scheduleCleanup } from "./cleanup";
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

export async function deliver(call: Call): Promise<Response> {
  const recipient = call.params.key;
  // The same answer for a wrong token and an unknown member, so the
  // response does not say who belongs to the community.
  if (!(await holdsDeliveryToken(call, recipient))) {
    throw new HttpError(403, "delivery token is missing or wrong");
  }
  const body = parseObject(call.body);
  const message = bytesField(body, "message", MESSAGE_MAX_BYTES);
  // The sender says whether the message needs the phone awake: a chat message or a call
  // does, a read mark or a vote does not. An app that does not send the field always wakes.
  if (body.wake !== undefined && typeof body.wake !== "boolean") {
    throw new HttpError(400, "wake must be true or false");
  }
  const wakesRecipient = body.wake !== false;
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
    return json({ id }, 201);
  }
  const rows = call.sql.exec<{ push_address: string | null }>("SELECT push_address FROM members WHERE public_key = ?", recipient).toArray();
  const pushAddress = rows[0]?.push_address;
  if (pushAddress && wakesRecipient) {
    await wake(call.env, pushAddress);
  }
  return json({ id }, 201);
}

export function listMessages(call: Call, member: Member): Response {
  const rows = call.sql
    .exec<{ id: number; body: ArrayBuffer; received_at: number }>(
      "SELECT id, body, received_at FROM messages WHERE recipient = ? ORDER BY id LIMIT ?",
      member.publicKey,
      MAILBOX_PAGE_SIZE,
    )
    .toArray();
  const messages = rows.map((row) => ({ id: row.id, message: toBase64Url(new Uint8Array(row.body)), receivedAt: row.received_at }));
  return json({ messages });
}

export function acknowledge(call: Call, member: Member): Response {
  const ids = parseObject(call.body).ids;
  if (!Array.isArray(ids) || ids.length === 0 || ids.length > ACK_MAX_IDS || !ids.every(Number.isSafeInteger)) {
    throw new HttpError(400, `ids must be a list of 1 to ${ACK_MAX_IDS} message ids`);
  }
  let deleted = 0;
  for (const id of ids) {
    deleted += call.sql.exec("DELETE FROM messages WHERE recipient = ? AND id = ? RETURNING id", member.publicKey, id).toArray().length;
  }
  return json({ deleted });
}
