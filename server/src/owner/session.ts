import { fromBase64Url, toBase64Url } from "../lib/bytes";
import { OWNER_SESSION_MS } from "../lib/limits";

const SESSION_PATTERN = /^(\d{1,15})\.([\w-]{43})$/;

function hmacKey(secret: Uint8Array<ArrayBuffer>, usages: ("sign" | "verify")[]): Promise<CryptoKey> {
  return crypto.subtle.importKey("raw", secret, { name: "HMAC", hash: "SHA-256" }, false, usages);
}

// A session is its expiry time and an HMAC of it under a secret only the server knows.
export async function signSession(secret: Uint8Array<ArrayBuffer>, now: number): Promise<string> {
  const expires = String(now + OWNER_SESSION_MS);
  const signature = await crypto.subtle.sign("HMAC", await hmacKey(secret, ["sign"]), new TextEncoder().encode(expires));
  return `${expires}.${toBase64Url(new Uint8Array(signature))}`;
}

export async function sessionIsValid(secret: Uint8Array<ArrayBuffer>, session: string, now: number): Promise<boolean> {
  const parts = SESSION_PATTERN.exec(session);
  if (!parts || Number(parts[1]) <= now) {
    return false;
  }
  const key = await hmacKey(secret, ["verify"]);
  return crypto.subtle.verify("HMAC", key, fromBase64Url(parts[2]), new TextEncoder().encode(parts[1]));
}
