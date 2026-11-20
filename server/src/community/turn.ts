import { HttpError, json } from "../lib/http";
import { TURN_TTL_SECONDS } from "../lib/limits";

const STUN_ONLY = { iceServers: [{ urls: ["stun:stun.cloudflare.com:3478"] }] };

export async function callServers(env: Pick<Env, "TURN_KEY_ID" | "TURN_KEY_API_TOKEN">): Promise<Response> {
  if (!env.TURN_KEY_ID || !env.TURN_KEY_API_TOKEN) {
    return json(STUN_ONLY);
  }
  const url = `https://rtc.live.cloudflare.com/v1/turn/keys/${encodeURIComponent(env.TURN_KEY_ID)}/credentials/generate-ice-servers`;
  const response = await fetch(url, {
    method: "POST",
    headers: { Authorization: `Bearer ${env.TURN_KEY_API_TOKEN}`, "Content-Type": "application/json" },
    body: JSON.stringify({ ttl: TURN_TTL_SECONDS }),
  });
  if (!response.ok) {
    throw new HttpError(502, `the TURN service answered ${response.status}`);
  }
  const answer = (await response.json()) as { iceServers?: unknown };
  if (!Array.isArray(answer.iceServers)) {
    throw new HttpError(502, "the TURN service sent an unexpected answer");
  }
  return json({ iceServers: answer.iceServers });
}
