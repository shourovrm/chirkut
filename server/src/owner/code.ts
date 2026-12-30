import { HttpError } from "../lib/http";

const BEARER = "Bearer ";

// The app signs its owner requests with the owner code itself. They share the sign-in's limit
// on wrong codes.
export async function requireOwnerCode(request: Request, env: Env): Promise<void> {
  const authorization = request.headers.get("Authorization") ?? "";
  const attempt = authorization.startsWith(BEARER) ? authorization.slice(BEARER.length) : "";
  const setup = env.SETUP.getByName("setup");
  const outcome = await setup.signIn(request.headers.get("CF-Connecting-IP") ?? "unknown", attempt);
  if (outcome === "limited") {
    throw new HttpError(429, "too many wrong codes, try again in a while");
  }
  if (outcome === "wrong") {
    throw new HttpError(403, "that is not the owner code");
  }
}
