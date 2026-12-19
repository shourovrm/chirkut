import { readJsonObject } from "./body";
import { limitCaller } from "./caller";
import { wakePhone } from "./fcm";
import { parseServiceAccount } from "./google-token";
import { HttpError, jsonResponse } from "./http";
import { HOUR_MS, MINUTE_MS, PUSH_ADDRESS_MAX_CHARS, WAKES_PER_ADDRESS_PER_HOUR, WAKE_BODY_MAX_BYTES, WAKE_CALLS_PER_IP_PER_MINUTE } from "./limits";
import { limiterName } from "./limiter-name";

export { limiterName };

// Characters that Firebase registration tokens are made of.
const PUSH_ADDRESS = new RegExp(`^[A-Za-z0-9_:-]{1,${PUSH_ADDRESS_MAX_CHARS}}$`);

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

export async function handleWake(request: Request, env: Cloudflare.Env): Promise<Response> {
  // Counted first, so a flood of junk costs the sender its allowance too.
  await limitCaller(request, env, { kind: "wake", limit: WAKE_CALLS_PER_IP_PER_MINUTE, windowMs: MINUTE_MS });
  const body = await readJsonObject(request, WAKE_BODY_MAX_BYTES);
  const pushAddress = readPushAddress(body);
  const urgent = readUrgent(body);
  // Checked before the limiter so a misconfigured relay holds no wake-up it cannot send.
  parseServiceAccount(env.FCM_SERVICE_ACCOUNT);

  const limiter = env.WAKE_LIMITER.getByName(await limiterName(pushAddress));
  const wait = await limiter.countCall("wakes", WAKES_PER_ADDRESS_PER_HOUR, HOUR_MS);
  if (wait > 0) {
    throw new HttpError(429, "this address was woken too often, try again later", { "Retry-After": String(wait) });
  }
  if ((await limiter.tryWake(pushAddress, urgent)) === "later") {
    return jsonResponse({ ok: true, held: true }, 202);
  }
  await wakePhone(env.FCM_SERVICE_ACCOUNT, pushAddress);
  return jsonResponse({ ok: true });
}
