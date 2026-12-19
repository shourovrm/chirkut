import { SELF, env } from "cloudflare:test";
import { fromBase64Url, randomToken, sha256, toBase64Url } from "../src/lib/bytes";

export const ORIGIN = "https://server.test";
export const PROFILE = "cHJvZmlsZQ";

export interface Person {
  publicKey: string;
  privateKey: CryptoKey;
  // What this person gives to contacts; the server only gets its hash.
  deliveryToken: string;
}

export async function newPerson(): Promise<Person> {
  const pair = (await crypto.subtle.generateKey("Ed25519", true, ["sign", "verify"])) as CryptoKeyPair;
  const publicKey = toBase64Url(new Uint8Array((await crypto.subtle.exportKey("raw", pair.publicKey)) as ArrayBuffer));
  return { publicKey, privateKey: pair.privateKey, deliveryToken: randomToken(32) };
}

interface SendOptions {
  as?: Person;
  // Plain objects are sent as JSON, bytes as they are.
  body?: object | Uint8Array;
  headers?: Record<string, string>;
  // Moves the signed time away from now, to test the clock check.
  clockOffsetSeconds?: number;
  // Signs a different body than the one sent, to test tampering.
  signedBody?: Uint8Array;
}

export async function send(method: string, path: string, options: SendOptions = {}): Promise<Response> {
  const headers = new Headers(options.headers);
  let body: Uint8Array | undefined;
  if (options.body instanceof Uint8Array) {
    body = options.body;
  } else if (options.body) {
    body = new TextEncoder().encode(JSON.stringify(options.body));
    headers.set("Content-Type", "application/json");
  }
  if (options.as) {
    const seconds = Math.floor(Date.now() / 1000) + (options.clockOffsetSeconds ?? 0);
    const bodyHash = toBase64Url(await sha256(options.signedBody ?? body ?? new Uint8Array(0)));
    const signed = new TextEncoder().encode(`${method}\n${path}\n${seconds}\n${bodyHash}`);
    const signature = toBase64Url(new Uint8Array(await crypto.subtle.sign("Ed25519", options.as.privateKey, signed)));
    headers.set("Authorization", `Chirkut ${options.as.publicKey}.${seconds}.${signature}`);
  }
  return SELF.fetch(ORIGIN + path, { method, headers, body });
}

export async function bodyOf<T = Record<string, unknown>>(response: Response): Promise<T> {
  return (await response.json()) as T;
}

export interface RecordDecision {
  seq: number;
  action: string;
  subject: string;
  data?: string;
}

// An admin record as the phones sign it; communityId is the community as members know it.
export async function signRecord(communityId: string, signer: Person, decision: RecordDecision) {
  const { seq, action, subject, data = "" } = decision;
  const text = `chirkut-admin-record\n${communityId}\n${seq}\n${action}\n${subject}\n${signer.publicKey}\n${data}`;
  const bytes = new TextEncoder().encode(text);
  const signature = toBase64Url(new Uint8Array(await crypto.subtle.sign("Ed25519", signer.privateKey, bytes)));
  return { seq, action, subject, signer: signer.publicKey, data, signature };
}

export interface TestCommunity {
  id: string;
  admin: Person;
  path: (rest: string) => string;
}

export async function startCommunity(): Promise<TestCommunity> {
  const id = randomToken(16);
  const admin = await newPerson();
  await env.COMMUNITY.getByName(id).create({ name: "Test community", adminKey: admin.publicKey, adminProfile: PROFILE });
  return { id, admin, path: (rest) => `/c/${id}${rest}` };
}

// Invite, join, approve, and register the delivery token, as the app would.
export async function addMember(community: TestCommunity): Promise<Person> {
  const person = await newPerson();
  const invite = await bodyOf<{ inviteCode: string }>(await send("POST", community.path("/invites"), { as: community.admin }));
  await send("POST", community.path("/join"), {
    body: { inviteCode: invite.inviteCode, memberKey: person.publicKey, profile: PROFILE },
  });
  await send("POST", community.path(`/members/${person.publicKey}/approve`), { as: community.admin });
  const tokenHash = toBase64Url(await sha256(fromBase64Url(person.deliveryToken)));
  await send("PUT", community.path("/me"), { as: person, body: { deliveryTokenHash: tokenHash } });
  return person;
}

export function deliveryRequest(community: TestCommunity, recipient: Person, message: Uint8Array | string, token = recipient.deliveryToken) {
  const bytes = typeof message === "string" ? new TextEncoder().encode(message) : message;
  return send("POST", community.path(`/mailboxes/${recipient.publicKey}`), {
    headers: { "Delivery-Token": token },
    body: { message: toBase64Url(bytes) },
  });
}
