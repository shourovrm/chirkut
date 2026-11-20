import { readJsonObject } from "./body";
import { sendWake } from "./fcm";
import { getAccessToken, parseServiceAccount } from "./google-token";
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

async function hashName(text: string): Promise<string> {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text));
  return [...new Uint8Array(digest)].map((byte) => byte.toString(16).padStart(2, "0")).join("");
}

export async function handleWake(request: Request, env: Cloudflare.Env): Promise<Response> {
  const pushAddress = readPushAddress(await readJsonObject(request, MAX_BODY_BYTES));
  // Checked before the limiter so a misconfigured relay does not use up anyone's allowance.
  const account = parseServiceAccount(env.FCM_SERVICE_ACCOUNT);

  const limiter = env.WAKE_LIMITER.getByName(await hashName(pushAddress));
  const verdict = await limiter.tryWake();
  if (!verdict.allowed) {
    throw new HttpError(429, "this push address was woken too recently", {
      "Retry-After": String(verdict.retryAfterSeconds),
    });
  }

  const accessToken = await getAccessToken(env.FCM_SERVICE_ACCOUNT as string, account);
  await sendWake(accessToken, account.project_id, pushAddress);
  return jsonResponse({ ok: true });
}
