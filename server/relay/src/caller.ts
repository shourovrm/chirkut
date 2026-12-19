import { HttpError } from "./http";
import { limiterName } from "./limiter-name";

// Throws 429 when the caller's IP address has made more than `limit` calls of this kind
// in the window. Without the header (local runs) all callers share one bucket.
export interface Allowance {
  kind: string;
  limit: number;
  windowMs: number;
}

export async function limitCaller(request: Request, env: Cloudflare.Env, { kind, limit, windowMs }: Allowance): Promise<void> {
  const ip = request.headers.get("CF-Connecting-IP") ?? "unknown";
  const limiter = env.WAKE_LIMITER.getByName(await limiterName(`${kind}:${ip}`));
  const wait = await limiter.countCall(kind, limit, windowMs);
  if (wait > 0) {
    throw new HttpError(429, "too many requests from this address, try again later", { "Retry-After": String(wait) });
  }
}
