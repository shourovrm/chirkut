import { afterEach, beforeEach, expect, test, vi } from "vitest";
import { wake } from "../src/community/wake";
import { toBase64Url } from "../src/lib/bytes";
import { type TestCommunity, addMember, deliveryRequest, send, startCommunity } from "./helpers";

let community: TestCommunity;
let relay: ReturnType<typeof vi.spyOn>;

beforeEach(async () => {
  community = await startCommunity();
  relay = vi.spyOn(globalThis, "fetch").mockResolvedValue(new Response(null, { status: 204 }));
});
afterEach(() => {
  vi.restoreAllMocks();
});

async function openLive(person: Awaited<ReturnType<typeof addMember>>): Promise<WebSocket> {
  const response = await send("GET", community.path("/live"), { as: person, headers: { Upgrade: "websocket" } });
  expect(response.status).toBe(101);
  const socket = response.webSocket as WebSocket;
  socket.accept();
  return socket;
}

test("a message arrives at once on the member's open WebSocket, and no wake-up is sent", async () => {
  const member = await addMember(community);
  await send("PUT", community.path("/me"), { as: member, body: { pushAddress: "push-1" } });
  const socket = await openLive(member);
  const arrived = new Promise<string>((resolve) => socket.addEventListener("message", (event) => resolve(event.data as string)));

  await deliveryRequest(community, member, "hello");
  const notice = JSON.parse(await arrived) as { id: number; message: string };
  expect(notice.message).toBe(toBase64Url(new TextEncoder().encode("hello")));
  expect(relay).not.toHaveBeenCalled();
});

test("a member with no open WebSocket is woken through the relay, with the push address only", async () => {
  const member = await addMember(community);
  await send("PUT", community.path("/me"), { as: member, body: { pushAddress: "push-1" } });
  relay.mockClear();
  await deliveryRequest(community, member, "hello");
  expect(relay).toHaveBeenCalledTimes(1);
  const [url, init] = relay.mock.calls[0] as [URL, RequestInit];
  expect(String(url)).toBe("https://relay.test/wake");
  expect(JSON.parse(init.body as string)).toEqual({ pushAddress: "push-1" });
});

function urgentDelivery(member: Awaited<ReturnType<typeof addMember>>, urgent: unknown): Promise<Response> {
  return send("POST", community.path(`/mailboxes/${member.publicKey}`), {
    headers: { "Delivery-Token": member.deliveryToken },
    body: { message: toBase64Url(new TextEncoder().encode("offer")), urgent },
  });
}

test("a WebSocket that has gone quiet does not hold back the wake-up", async () => {
  const member = await addMember(community);
  await send("PUT", community.path("/me"), { as: member, body: { pushAddress: "push-1" } });
  await openLive(member);
  relay.mockClear();
  vi.useFakeTimers({ toFake: ["Date"] });
  try {
    vi.setSystemTime(Date.now() + 25_000);
    await deliveryRequest(community, member, "hello");
  } finally {
    vi.useRealTimers();
  }
  expect(relay).toHaveBeenCalledTimes(1);
});

test("an urgent message wakes the member even with an open WebSocket, and says so to the relay", async () => {
  const member = await addMember(community);
  await send("PUT", community.path("/me"), { as: member, body: { pushAddress: "push-1" } });
  await openLive(member);
  relay.mockClear();
  expect((await urgentDelivery(member, true)).status).toBe(201);
  expect(relay).toHaveBeenCalledTimes(1);
  const [, init] = relay.mock.calls[0] as [URL, RequestInit];
  expect(JSON.parse(init.body as string)).toEqual({ pushAddress: "push-1", urgent: true });
});

test("an urgent field that is not true or false is refused", async () => {
  expect((await urgentDelivery(await addMember(community), "yes")).status).toBe(400);
});

test("a message the sender marks wake: false is kept without waking the member", async () => {
  const member = await addMember(community);
  await send("PUT", community.path("/me"), { as: member, body: { pushAddress: "push-1" } });
  relay.mockClear();
  const response = await send("POST", community.path(`/mailboxes/${member.publicKey}`), {
    headers: { "Delivery-Token": member.deliveryToken },
    body: { message: toBase64Url(new TextEncoder().encode("read up to 7")), wake: false },
  });
  expect(response.status).toBe(201);
  expect(relay).not.toHaveBeenCalled();
});

test("a wake field that is not true or false is refused", async () => {
  const member = await addMember(community);
  const response = await send("POST", community.path(`/mailboxes/${member.publicKey}`), {
    headers: { "Delivery-Token": member.deliveryToken },
    body: { message: toBase64Url(new TextEncoder().encode("hello")), wake: "no" },
  });
  expect(response.status).toBe(400);
});

test("a member without a push address is not woken", async () => {
  const member = await addMember(community);
  relay.mockClear();
  await deliveryRequest(community, member, "hello");
  expect(relay).not.toHaveBeenCalled();
});

test("a relay that is down does not fail the delivery", async () => {
  const member = await addMember(community);
  await send("PUT", community.path("/me"), { as: member, body: { pushAddress: "push-1" } });
  relay.mockRejectedValue(new Error("offline"));
  expect((await deliveryRequest(community, member, "hello")).status).toBe(201);
});

test("with no RELAY_URL the wake-up is skipped", async () => {
  relay.mockClear();
  await wake({ RELAY_URL: "" } as Env, "push-1", false);
  expect(relay).not.toHaveBeenCalled();
});

test("/live needs a WebSocket upgrade and a signed member", async () => {
  const member = await addMember(community);
  expect((await send("GET", community.path("/live"), { as: member })).status).toBe(426);
  expect((await send("GET", community.path("/live"), { headers: { Upgrade: "websocket" } })).status).toBe(401);
});

test("a removed member's WebSocket is closed", async () => {
  const member = await addMember(community);
  const socket = await openLive(member);
  const closed = new Promise<number>((resolve) => socket.addEventListener("close", (event) => resolve(event.code)));
  await send("POST", community.path(`/members/${member.publicKey}/remove`), { as: community.admin });
  expect(await closed).toBe(1000);
});
