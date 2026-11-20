import { beforeEach, expect, test } from "vitest";
import { type TestCommunity, addMember, bodyOf, send, startCommunity } from "./helpers";

let community: TestCommunity;
beforeEach(async () => {
  community = await startCommunity();
});

test("a member stores a file in several chunks and anyone with the id gets the same bytes", async () => {
  const member = await addMember(community);
  const file = new Uint8Array(2.5 * 1024 * 1024).map((_, index) => index % 251);
  const stored = await send("POST", community.path("/files"), { as: member, body: file });
  expect(stored.status).toBe(201);
  const { id } = await bodyOf<{ id: string }>(stored);

  const downloaded = await send("GET", community.path(`/files/${id}`));
  expect(downloaded.status).toBe(200);
  expect(new Uint8Array(await downloaded.arrayBuffer())).toEqual(file);
});

test("a file of exactly 30 MB is accepted and one byte more is refused", async () => {
  const member = await addMember(community);
  const exact = await send("POST", community.path("/files"), { as: member, body: new Uint8Array(30 * 1024 * 1024) });
  expect(exact.status).toBe(201);
  const over = await send("POST", community.path("/files"), { as: member, body: new Uint8Array(30 * 1024 * 1024 + 1) });
  expect(over.status).toBe(413);
  expect(await bodyOf(over)).toEqual({ error: expect.any(String) });
});

test("an empty upload, an upload without a signature and an unknown id are refused", async () => {
  const member = await addMember(community);
  expect((await send("POST", community.path("/files"), { as: member, body: new Uint8Array(0) })).status).toBe(400);
  expect((await send("POST", community.path("/files"), { body: new Uint8Array(4) })).status).toBe(401);
  expect((await send("GET", community.path(`/files/${"A".repeat(22)}`))).status).toBe(404);
});
