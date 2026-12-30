import { randomToken, sameSecret, sha256, toBase64Url } from "../lib/bytes";
import { HttpError, json } from "../lib/http";
import { INVITE_DEFAULT_SECONDS, INVITE_LIFETIMES_SECONDS, INVITE_USES, PROFILE_MAX_CHARS } from "../lib/limits";
import { base64urlField, keyField, parseObject, textField } from "../lib/validate";
import type { Call } from "./call";
import { linkPage } from "./link-page";
import { RECOVERY_HASH } from "./owner";
import { roleOf } from "./members";
import { communityName } from "./name";
import { signedCommunityId } from "./records";

// The hash, the expiry time (milliseconds) and the uses left of the open invite, in one value so
// they are never read apart. An invite stored before group invites existed has no uses: it works once.
export const INVITE_HASH = "invite_hash";
const INVITE_SEPARATOR = ":";

interface OpenInvite {
  hash: string;
  expiresAt: number;
  usesLeft: number;
}

export function describeCommunity(call: Call): Response {
  const name = communityName(call.sql);
  // Someone who tapped an invite link or a contact code gets a page; the app gets the data.
  if (call.request.headers.get("Sec-Fetch-Mode") === "navigate") {
    return linkPage(name);
  }
  // Joining always needs an invite; the field is there so the app can ask. The records of a
  // community that moved here stay signed for its first id, which a new phone has to know.
  return json({ name, inviteRequired: true, community: signedCommunityId(call) });
}

function oneOf(value: unknown, name: string, allowed: number[]): number {
  if (typeof value !== "number" || !allowed.includes(value)) {
    throw new HttpError(400, `${name} must be one of ${allowed.join(", ")}`);
  }
  return value;
}

// An older app sends no body, or no uses, and gets an invite for one person.
function inviteTerms(body: Uint8Array): { seconds: number; uses: number } {
  if (body.length === 0) return { seconds: INVITE_DEFAULT_SECONDS, uses: 1 };
  const { expiresInSeconds, uses = 1 } = parseObject(body);
  return {
    seconds: oneOf(expiresInSeconds, "expiresInSeconds", INVITE_LIFETIMES_SECONDS),
    uses: oneOf(uses, "uses", INVITE_USES),
  };
}

function storeInvite(sql: SqlStorage, invite: OpenInvite): void {
  const value = [invite.hash, invite.expiresAt, invite.usesLeft].join(INVITE_SEPARATOR);
  sql.exec("INSERT OR REPLACE INTO meta (name, value) VALUES (?, ?)", INVITE_HASH, value);
}

// One open invite at a time: a new one replaces the old.
export async function createInvite(call: Call): Promise<Response> {
  const terms = inviteTerms(call.body);
  const expiresAt = Date.now() + terms.seconds * 1000;
  const code = randomToken(16);
  const hash = toBase64Url(await sha256(new TextEncoder().encode(code)));
  storeInvite(call.sql, { hash, expiresAt, usesLeft: terms.uses });
  return json({ inviteCode: code, expiresAt, uses: terms.uses }, 201);
}

function storedValue(sql: SqlStorage, name: string): string | undefined {
  return sql.exec<{ value: string }>("SELECT value FROM meta WHERE name = ?", name).toArray()[0]?.value;
}

async function recoveryOpens(sql: SqlStorage, codeHash: string): Promise<boolean> {
  const hash = storedValue(sql, RECOVERY_HASH);
  return hash !== undefined && (await sameSecret(hash, codeHash));
}

// The open invite this code belongs to, or null. Nothing here waits, so two people who join at
// the same moment cannot both take the last use. Both sides are hashes, so a timing difference
// reveals nothing usable. An invite stored without an expiry gives NaN, never in the future.
function inviteOpenedBy(sql: SqlStorage, codeHash: string): OpenInvite | null {
  const [hash, expiresAt, usesLeft = "1"] = (storedValue(sql, INVITE_HASH) ?? "").split(INVITE_SEPARATOR);
  if (hash !== codeHash || !(Date.now() < Number(expiresAt))) return null;
  return { hash, expiresAt: Number(expiresAt), usesLeft: Number(usesLeft) };
}

function useInvite(sql: SqlStorage, invite: OpenInvite): void {
  if (invite.usesLeft > 1) {
    storeInvite(sql, { ...invite, usesLeft: invite.usesLeft - 1 });
  } else {
    sql.exec("DELETE FROM meta WHERE name = ?", INVITE_HASH);
  }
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
  const invite = inviteOpenedBy(call.sql, codeHash);
  if (!recovering && !invite) {
    throw new HttpError(403, "the invite code is wrong, already used or expired");
  }
  if (roleOf(call.sql, memberKey) !== null) {
    throw new HttpError(409, "that key is already a member or waiting");
  }
  const role = invite ? "pending" : "admin";
  call.sql.exec("INSERT INTO members (public_key, role, profile) VALUES (?, ?, ?)", memberKey, role, profile);
  if (invite) {
    useInvite(call.sql, invite);
    return json({ status: "waiting" }, 202);
  }
  call.sql.exec("DELETE FROM meta WHERE name = ?", RECOVERY_HASH);
  return json({ status: "admin" }, 201);
}
