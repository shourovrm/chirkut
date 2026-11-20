import { env } from "cloudflare:workers";
import { vi } from "vitest";
import worker from "../src/index";

export const READ_TOKEN = "test-read-token";

function toBase64(bytes: ArrayBuffer): string {
  return btoa(String.fromCharCode(...new Uint8Array(bytes)));
}

// A fresh key per test, so the access-token cache of one test never serves another.
export async function makeServiceAccount() {
  const pair = (await crypto.subtle.generateKey(
    { name: "RSASSA-PKCS1-v1_5", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" },
    true,
    ["sign", "verify"],
  )) as CryptoKeyPair;
  const pkcs8 = (await crypto.subtle.exportKey("pkcs8", pair.privateKey)) as ArrayBuffer;
  const secret = JSON.stringify({
    client_email: "relay@demo.iam.gserviceaccount.com",
    project_id: "demo-project",
    private_key: `-----BEGIN PRIVATE KEY-----\n${toBase64(pkcs8)}\n-----END PRIVATE KEY-----\n`,
  });
  return { secret, publicKey: pair.publicKey };
}

export function call(path: string, init: RequestInit = {}, overrides: Partial<Cloudflare.Env> = {}) {
  return worker.fetch(new Request(`https://relay.test${path}`, init), { ...env, ...overrides });
}

export function postJson(path: string, body: unknown, overrides: Partial<Cloudflare.Env> = {}) {
  return call(path, { method: "POST", body: JSON.stringify(body) }, overrides);
}

export interface GoogleMock {
  tokenRequests: Request[];
  messageRequests: { request: Request; body: any }[];
}

// Google is never called for real: both endpoints are answered here.
export function mockGoogle(options: { messageStatus?: number; messageBody?: unknown; tokenStatus?: number; expiresIn?: number } = {}) {
  const mock: GoogleMock = { tokenRequests: [], messageRequests: [] };
  vi.spyOn(globalThis, "fetch").mockImplementation(async (input, init) => {
    const request = new Request(input, init);
    const url = new URL(request.url);
    if (url.href === "https://oauth2.googleapis.com/token") {
      mock.tokenRequests.push(request);
      return Response.json(
        { access_token: `token-${mock.tokenRequests.length}`, expires_in: options.expiresIn ?? 3600 },
        { status: options.tokenStatus ?? 200 },
      );
    }
    if (url.href === "https://fcm.googleapis.com/v1/projects/demo-project/messages:send") {
      mock.messageRequests.push({ request, body: await request.clone().json() });
      return Response.json(options.messageBody ?? { name: "messages/1" }, { status: options.messageStatus ?? 200 });
    }
    throw new Error(`unexpected outgoing request to ${url.href}`);
  });
  return mock;
}
