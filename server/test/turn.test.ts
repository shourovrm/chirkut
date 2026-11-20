import { afterEach, beforeEach, expect, test, vi } from "vitest";
import { callServers } from "../src/community/turn";
import { type TestCommunity, addMember, bodyOf, send, startCommunity } from "./helpers";

const ICE = { iceServers: [{ urls: ["stun:stun.cloudflare.com:3478"] }, { urls: ["turn:turn.cloudflare.com:3478"], username: "u", credential: "p" }] };

let community: TestCommunity;
let cloudflare: ReturnType<typeof vi.spyOn>;
beforeEach(async () => {
  community = await startCommunity();
  cloudflare = vi.spyOn(globalThis, "fetch").mockImplementation(async () => Response.json(ICE, { status: 201 }));
});
afterEach(() => {
  vi.restoreAllMocks();
});

test("with the TURN variables set, a member gets short-lived credentials from Cloudflare", async () => {
  const member = await addMember(community);
  const response = await send("GET", community.path("/turn"), { as: member });
  expect(await bodyOf(response)).toEqual(ICE);
  const [url, init] = cloudflare.mock.calls[0] as [string, RequestInit];
  expect(url).toBe("https://rtc.live.cloudflare.com/v1/turn/keys/turn-key-id/credentials/generate-ice-servers");
  expect((init.headers as Record<string, string>).Authorization).toBe("Bearer turn-token");
  expect(JSON.parse(init.body as string)).toEqual({ ttl: 14400 });
});

test("without the variables the answer is STUN only and Cloudflare is not called", async () => {
  const response = await callServers({ TURN_KEY_ID: "", TURN_KEY_API_TOKEN: undefined });
  expect(await response.json()).toEqual({ iceServers: [{ urls: ["stun:stun.cloudflare.com:3478"] }] });
  expect(cloudflare).not.toHaveBeenCalled();
});

test("a failing TURN service is a 502 with a JSON error", async () => {
  cloudflare.mockResolvedValue(new Response("no", { status: 500 }));
  const member = await addMember(community);
  const response = await send("GET", community.path("/turn"), { as: member });
  expect(response.status).toBe(502);
  expect(await bodyOf(response)).toEqual({ error: expect.any(String) });
});

test("the credentials are for members only", async () => {
  expect((await send("GET", community.path("/turn"))).status).toBe(401);
});
