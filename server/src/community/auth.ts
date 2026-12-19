import { fromBase64Url, sha256, toBase64Url } from "../lib/bytes";
import { CLOCK_SKEW_SECONDS } from "../lib/limits";
import { HttpError } from "../lib/http";
import type { Call, Guest, Member } from "./call";
import { guestOf, guestTokenHash } from "./guests";
import { roleOf } from "./members";

const AUTHORIZATION_PATTERN = /^Chirkut ([\w-]{43})\.(\d{1,12})\.([\w-]{86})$/;

// Returns the public key that signed the request; throws 401 otherwise.
async function verifySignature(request: Request, body: Uint8Array): Promise<string> {
  const header = request.headers.get("Authorization");
  if (!header) {
    throw new HttpError(401, "Authorization header is missing");
  }
  const parts = AUTHORIZATION_PATTERN.exec(header);
  if (!parts) {
    throw new HttpError(401, "Authorization header is malformed");
  }
  const [, publicKey, seconds, signature] = parts;
  if (Math.abs(Date.now() / 1000 - Number(seconds)) > CLOCK_SKEW_SECONDS) {
    throw new HttpError(401, `request time is more than ${CLOCK_SKEW_SECONDS} seconds from the server clock`);
  }
  const bodyHash = toBase64Url(await sha256(body));
  const signed = new TextEncoder().encode(`${request.method}\n${new URL(request.url).pathname}\n${seconds}\n${bodyHash}`);
  let valid: boolean;
  try {
    const key = await crypto.subtle.importKey("raw", fromBase64Url(publicKey), "Ed25519", false, ["verify"]);
    valid = await crypto.subtle.verify("Ed25519", key, fromBase64Url(signature), signed);
  } catch {
    valid = false;
  }
  if (!valid) {
    throw new HttpError(401, "signature does not match");
  }
  return publicKey;
}

export async function signedMember(call: Call): Promise<Member> {
  const publicKey = await verifySignature(call.request, call.body);
  const role = roleOf(call.sql, publicKey);
  if (role !== "admin" && role !== "member") {
    throw new HttpError(403, "not a member of this community");
  }
  return { publicKey, role };
}

export async function signedGuest(call: Call): Promise<Guest> {
  const publicKey = await verifySignature(call.request, call.body);
  const guest = guestOf(call.sql, publicKey);
  if (!guest) {
    throw new HttpError(403, "no guest pass for this key, or it has ended");
  }
  return guest;
}

export function requireAdmin(member: Member): void {
  if (member.role !== "admin") {
    throw new HttpError(403, "only an admin can do this");
  }
}

// Sealed sending: the token proves the sender was given it by this member,
// and says nothing about who the sender is. Only the token's hash is stored.
export async function holdsDeliveryToken(call: Call, memberKey: string): Promise<boolean> {
  const token = call.request.headers.get("Delivery-Token");
  if (!token || !/^[\w-]{43}$/.test(token)) {
    return false;
  }
  const rows = call.sql
    .exec<{ token_hash: string | null }>("SELECT token_hash FROM members WHERE public_key = ? AND role != 'pending'", memberKey)
    .toArray();
  const stored = rows[0]?.token_hash ?? guestTokenHash(call.sql, memberKey);
  if (!stored) {
    return false;
  }
  // Both sides are hashes, so a timing difference reveals nothing usable.
  return toBase64Url(await sha256(fromBase64Url(token))) === stored;
}
