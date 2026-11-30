import { readJsonObject } from "./body";
import { wakePhone } from "./fcm";
import { parseServiceAccount } from "./google-token";
import { HttpError, jsonResponse } from "./http";

const MAX_BODY_BYTES = 4096;
// Characters that Firebase registration tokens are made of.
const PUSH_ADDRESS = /^[A-Za-z0-9_:-]{1,4096}$/;

function readPushAddress(body: Record<string, unknown>): string {
  const { pushAddress } = body;
  if (typeof pushAddress !== "string" || !PUSH_ADDRESS.test(pushAddress)) {
    throw new HttpError(400, "pushAddress must be a Firebase registration token");
  }
  return pushAddress;
}

function readUrgent(body: Record<string, unknown>): boolean {
  const { urgent = false } = body;
  if (typeof urgent !== "boolean") {
    throw new HttpError(400, "urgent must be true or false");
  }
  return urgent;
}

export async function limiterName(text: string): Promise<string> {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text));
  return [...new Uint8Array(digest)].map((byte) => byte.toString(16).padStart(2, "0")).join("");
}

export async function handleWake(request: Request, env: Cloudflare.Env): Promise<Response> {
  const body = await readJsonObject(request, MAX_BODY_BYTES);
  const pushAddress = readPushAddress(body);
  const urgent = readUrgent(body);
  // Checked before the limiter so a misconfigured relay holds no wake-up it cannot send.
  parseServiceAccount(env.FCM_SERVICE_ACCOUNT);

  const limiter = env.WAKE_LIMITER.getByName(await limiterName(pushAddress));
  if ((await limiter.tryWake(pushAddress, urgent)) === "later") {
    return jsonResponse({ ok: true, held: true }, 202);
  }
  await wakePhone(env.FCM_SERVICE_ACCOUNT, pushAddress);
  return jsonResponse({ ok: true });
}
