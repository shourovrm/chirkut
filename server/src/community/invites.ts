import { randomToken, sameSecret, sha256, toBase64Url } from "../lib/bytes";
import { HttpError, json } from "../lib/http";
import { INVITE_DEFAULT_SECONDS, INVITE_LIFETIMES_SECONDS, PROFILE_MAX_CHARS } from "../lib/limits";
import { base64urlField, keyField, parseObject, textField } from "../lib/validate";
import type { Call } from "./call";
import { RECOVERY_HASH } from "./owner";
import { roleOf } from "./members";

// The hash and the expiry time (milliseconds) of the open invite, in one value so one is never
// read without the other. An invite stored before expiry existed is only a hash.
const INVITE_HASH = "invite_hash";
const INVITE_SEPARATOR = ":";

export function describeCommunity(call: Call): Response {
  const name = call.sql.exec<{ value: string }>("SELECT value FROM meta WHERE name = 'name'").one().value;
  // Joining always needs an invite; the field is there so the app can ask.
  return json({ name, inviteRequired: true });
}

// An older app sends no body and gets the default lifetime.
function lifetimeSeconds(body: Uint8Array): number {
  if (body.length === 0) return INVITE_DEFAULT_SECONDS;
  const requested = parseObject(body).expiresInSeconds;
  if (typeof requested !== "number" || !INVITE_LIFETIMES_SECONDS.includes(requested)) {
    throw new HttpError(400, `expiresInSeconds must be one of ${INVITE_LIFETIMES_SECONDS.join(", ")}`);
  }
  return requested;
}

// One open invite at a time: a new one replaces the old.
export async function createInvite(call: Call): Promise<Response> {
  const expiresAt = Date.now() + lifetimeSeconds(call.body) * 1000;
  const code = randomToken(16);
  const hash = toBase64Url(await sha256(new TextEncoder().encode(code)));
  const value = hash + INVITE_SEPARATOR + expiresAt;
  call.sql.exec("INSERT OR REPLACE INTO meta (name, value) VALUES (?, ?)", INVITE_HASH, value);
  return json({ inviteCode: code, expiresAt }, 201);
}

function storedValue(sql: SqlStorage, name: string): string | undefined {
  return sql.exec<{ value: string }>("SELECT value FROM meta WHERE name = ?", name).toArray()[0]?.value;
}

async function recoveryOpens(sql: SqlStorage, codeHash: string): Promise<boolean> {
  const hash = storedValue(sql, RECOVERY_HASH);
  return hash !== undefined && (await sameSecret(hash, codeHash));
}

// The code is compared first and the expiry second, whoever asks. A stored invite without an
// expiry gives NaN, which is never in the future.
async function inviteOpens(sql: SqlStorage, codeHash: string): Promise<boolean> {
  const stored = storedValue(sql, INVITE_HASH);
  if (stored === undefined) return false;
  const [hash, expiresAt] = stored.split(INVITE_SEPARATOR);
  return (await sameSecret(hash, codeHash)) && Date.now() < Number(expiresAt);
}

// An invite makes a member who waits for approval. The owner's recovery code makes an
// approved admin at once, so a community whose admins are all gone can be taken back.
export async function join(call: Call): Promise<Response> {
  const body = parseObject(call.body);
  const code = textField(body, "inviteCode", 64);
  const memberKey = keyField(body, "memberKey");
  const profile = base64urlField(body, "profile", PROFILE_MAX_CHARS);

  const codeHash = toBase64Url(await sha256(new TextEncoder().encode(code)));
  const recovering = await recoveryOpens(call.sql, codeHash);
  if (!recovering && !(await inviteOpens(call.sql, codeHash))) {
    throw new HttpError(403, "the invite code is wrong, already used or expired");
  }
  if (roleOf(call.sql, memberKey) !== null) {
    throw new HttpError(409, "that key is already a member or waiting");
  }
  const role = recovering ? "admin" : "pending";
  call.sql.exec("INSERT INTO members (public_key, role, profile) VALUES (?, ?, ?)", memberKey, role, profile);
  call.sql.exec("DELETE FROM meta WHERE name = ?", recovering ? RECOVERY_HASH : INVITE_HASH);
  return recovering ? json({ status: "admin" }, 201) : json({ status: "waiting" }, 202);
}
