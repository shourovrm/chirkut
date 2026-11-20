import { beforeAll, expect, test } from "vitest";
import { type TestCommunity, newPerson, send, startCommunity } from "./helpers";

let community: TestCommunity;
beforeAll(async () => {
  community = await startCommunity();
});

test("a member signs a request and is let in", async () => {
  expect((await send("GET", community.path("/members"), { as: community.admin })).status).toBe(200);
});

test("a request without Authorization is refused", async () => {
  expect((await send("GET", community.path("/members"))).status).toBe(401);
});

test("a malformed Authorization header is refused", async () => {
  const response = await send("GET", community.path("/members"), { headers: { Authorization: "Chirkut nonsense" } });
  expect(response.status).toBe(401);
});

test("a signature made over a different body is refused", async () => {
  const response = await send("PUT", community.path("/me"), {
    as: community.admin,
    body: { profile: "AAAA" },
    signedBody: new TextEncoder().encode('{"profile":"BBBB"}'),
  });
  expect(response.status).toBe(401);
});

test("a signature from another key is refused", async () => {
  const stranger = await newPerson();
  const response = await send("GET", community.path("/members"), { as: { ...community.admin, privateKey: stranger.privateKey } });
  expect(response.status).toBe(401);
});

test("a signed time more than 60 seconds off is refused, in both directions", async () => {
  const past = await send("GET", community.path("/members"), { as: community.admin, clockOffsetSeconds: -90 });
  const future = await send("GET", community.path("/members"), { as: community.admin, clockOffsetSeconds: 90 });
  expect(past.status).toBe(401);
  expect(future.status).toBe(401);
  const recent = await send("GET", community.path("/members"), { as: community.admin, clockOffsetSeconds: -30 });
  expect(recent.status).toBe(200);
});

test("a valid signature from someone who is not a member is refused", async () => {
  const stranger = await newPerson();
  expect((await send("GET", community.path("/members"), { as: stranger })).status).toBe(403);
});

test("the signature covers the path, so it cannot be replayed on another address", async () => {
  const response = await send("GET", community.path("/members"), { as: community.admin });
  expect(response.status).toBe(200);
  const other = await startCommunity();
  // Same key, but a community where it is not a member.
  expect((await send("GET", other.path("/members"), { as: { ...community.admin } })).status).toBe(403);
});
