import { randomToken, sha256, toBase64Url } from "../lib/bytes";
import { HttpError, json } from "../lib/http";
import { GUEST_PASS_DAYS, GUEST_PASSES_MAX_OPEN } from "../lib/limits";
import { keyField, parseObject, textField } from "../lib/validate";
import type { Call, Guest, Member } from "./call";
import { scheduleCleanup } from "./cleanup";

const DAY_MS = 24 * 60 * 60 * 1000;

function hashOf(pass: string): Promise<string> {
  return sha256(new TextEncoder().encode(pass)).then(toBase64Url);
}

// A member lends a mailbox to one person for a while. The pass is shown once; only its hash is stored.
export async function createGuestPass(call: Call, member: Member): Promise<Response> {
  const days = parseObject(call.body).days;
  if (typeof days !== "number" || !GUEST_PASS_DAYS.includes(days)) {
    throw new HttpError(400, `days must be one of ${GUEST_PASS_DAYS.join(", ")}`);
  }
  const now = Date.now();
  const open = call.sql
    .exec<{ total: number }>("SELECT count(*) AS total FROM guests WHERE member_key = ? AND expires_at > ?", member.publicKey, now)
    .one().total;
  if (open >= GUEST_PASSES_MAX_OPEN) {
    throw new HttpError(429, `a member can have at most ${GUEST_PASSES_MAX_OPEN} guest passes open`);
  }
  const pass = randomToken(32);
  const expiresAt = now + days * DAY_MS;
  call.sql.exec("INSERT INTO guests (pass_hash, member_key, expires_at) VALUES (?, ?, ?)", await hashOf(pass), member.publicKey, expiresAt);
  await scheduleCleanup(call.state);
  return json({ pass, expiresAt }, 201);
}

export function listGuestPasses(call: Call, member: Member): Response {
  const rows = call.sql
    .exec<{ guest_key: string | null; expires_at: number }>(
      "SELECT guest_key, expires_at FROM guests WHERE member_key = ? AND expires_at > ? ORDER BY rowid",
      member.publicKey,
      Date.now(),
    )
    .toArray();
  return json({ guests: rows.map((row) => ({ guestKey: row.guest_key, expiresAt: row.expires_at })) });
}

// The guest has no signature of this community yet, so the pass stands for one. The same answer
// for an unknown pass and an ended one.
export async function redeemGuestPass(call: Call): Promise<Response> {
  const body = parseObject(call.body);
  const pass = textField(body, "pass", 64);
  const guestKey = keyField(body, "publicKey");
  const tokenHash = keyField(body, "deliveryTokenHash");
  const found = call.sql
    .exec<{ member_key: string; expires_at: number; guest_key: string | null }>(
      "SELECT member_key, expires_at, guest_key FROM guests WHERE pass_hash = ? AND expires_at > ?",
      await hashOf(pass),
      Date.now(),
    )
    .toArray()[0];
  if (!found) {
    throw new HttpError(404, "this guest pass is unknown or has ended");
  }
  if (found.guest_key !== null && found.guest_key !== guestKey) {
    throw new HttpError(409, "this guest pass is already in use");
  }
  call.sql.exec("UPDATE guests SET guest_key = ?, token_hash = ? WHERE pass_hash = ?", guestKey, tokenHash, await hashOf(pass));
  return json({ memberKey: found.member_key, expiresAt: found.expires_at });
}

export function endGuestPass(call: Call, member: Member): Response {
  const ended = call.sql
    .exec("DELETE FROM guests WHERE guest_key = ? AND member_key = ? RETURNING guest_key", call.params.key, member.publicKey)
    .toArray();
  if (ended.length === 0) {
    throw new HttpError(404, "you have no guest with that key");
  }
  dropMailbox(call.sql, call.params.key);
  return json({ ok: true });
}

// The guest the signed request comes from, if its pass is still good.
export function guestOf(sql: SqlStorage, publicKey: string): Guest | null {
  const rows = sql
    .exec<{ member_key: string }>("SELECT member_key FROM guests WHERE guest_key = ? AND expires_at > ?", publicKey, Date.now())
    .toArray();
  return rows.length === 0 ? null : { publicKey, memberKey: rows[0].member_key };
}

// The stored hash of the delivery token a guest gave, while its pass is good.
export function guestTokenHash(sql: SqlStorage, guestKey: string): string | null {
  const rows = sql
    .exec<{ token_hash: string | null }>("SELECT token_hash FROM guests WHERE guest_key = ? AND expires_at > ?", guestKey, Date.now())
    .toArray();
  return rows[0]?.token_hash ?? null;
}

function dropMailbox(sql: SqlStorage, guestKey: string): void {
  sql.exec("DELETE FROM messages WHERE recipient = ?", guestKey);
  sql.exec("DELETE FROM mailbox_rate WHERE recipient = ?", guestKey);
}

// Passes that ran out, and the mailboxes they had.
export function dropEndedGuests(sql: SqlStorage): void {
  const ended = sql.exec<{ guest_key: string | null }>("DELETE FROM guests WHERE expires_at <= ? RETURNING guest_key", Date.now()).toArray();
  for (const row of ended) {
    if (row.guest_key) dropMailbox(sql, row.guest_key);
  }
}

// A member who leaves takes the passes it lent along.
export function dropGuestsOf(sql: SqlStorage, memberKey: string): void {
  const ended = sql.exec<{ guest_key: string | null }>("DELETE FROM guests WHERE member_key = ? RETURNING guest_key", memberKey).toArray();
  for (const row of ended) {
    if (row.guest_key) dropMailbox(sql, row.guest_key);
  }
}
