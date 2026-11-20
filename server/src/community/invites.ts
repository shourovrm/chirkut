import { randomToken, sameSecret, sha256, toBase64Url } from "../lib/bytes";
import { HttpError, json } from "../lib/http";
import { PROFILE_MAX_CHARS } from "../lib/limits";
import { base64urlField, keyField, parseObject, textField } from "../lib/validate";
import type { Call } from "./call";
import { RECOVERY_HASH } from "./owner";
import { roleOf } from "./members";

const INVITE_HASH = "invite_hash";

export function describeCommunity(call: Call): Response {
  const name = call.sql.exec<{ value: string }>("SELECT value FROM meta WHERE name = 'name'").one().value;
  // Joining always needs an invite; the field is there so the app can ask.
  return json({ name, inviteRequired: true });
}

// One open invite at a time: a new one replaces the old.
export async function createInvite(call: Call): Promise<Response> {
  const code = randomToken(16);
  const hash = toBase64Url(await sha256(new TextEncoder().encode(code)));
  call.sql.exec("INSERT OR REPLACE INTO meta (name, value) VALUES (?, ?)", INVITE_HASH, hash);
  return json({ inviteCode: code }, 201);
}

async function opensWith(sql: SqlStorage, name: string, codeHash: string): Promise<boolean> {
  const rows = sql.exec<{ value: string }>("SELECT value FROM meta WHERE name = ?", name).toArray();
  return rows[0] !== undefined && (await sameSecret(rows[0].value, codeHash));
}

// An invite makes a member who waits for approval. The owner's recovery code makes an
// approved admin at once, so a community whose admins are all gone can be taken back.
export async function join(call: Call): Promise<Response> {
  const body = parseObject(call.body);
  const code = textField(body, "inviteCode", 64);
  const memberKey = keyField(body, "memberKey");
  const profile = base64urlField(body, "profile", PROFILE_MAX_CHARS);

  const codeHash = toBase64Url(await sha256(new TextEncoder().encode(code)));
  const recovering = await opensWith(call.sql, RECOVERY_HASH, codeHash);
  if (!recovering && !(await opensWith(call.sql, INVITE_HASH, codeHash))) {
    throw new HttpError(403, "the invite code is wrong or already used");
  }
  if (roleOf(call.sql, memberKey) !== null) {
    throw new HttpError(409, "that key is already a member or waiting");
  }
  const role = recovering ? "admin" : "pending";
  call.sql.exec("INSERT INTO members (public_key, role, profile) VALUES (?, ?, ?)", memberKey, role, profile);
  call.sql.exec("DELETE FROM meta WHERE name = ?", recovering ? RECOVERY_HASH : INVITE_HASH);
  return recovering ? json({ status: "admin" }, 201) : json({ status: "waiting" }, 202);
}
