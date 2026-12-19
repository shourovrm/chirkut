import { env, runInDurableObject } from "cloudflare:test";
import { beforeEach, expect, test } from "vitest";
import { KEY_PACKAGE_TAKES_PER_HOUR } from "../src/lib/limits";
import { type Person, type TestCommunity, addMember, bodyOf, send, startCommunity } from "./helpers";

let community: TestCommunity;
beforeEach(async () => {
  community = await startCommunity();
});

function upload(person: Person, body: object) {
  return send("POST", community.path("/key-packages"), { as: person, body });
}

function take(owner: Person, taker: Person) {
  return send("POST", community.path(`/members/${owner.publicKey}/key-package`), { as: taker });
}

function storedFor(owner: Person): Promise<number> {
  return runInDurableObject(env.COMMUNITY.getByName(community.id), (_instance, state) =>
    state.storage.sql.exec("SELECT count(*) AS total FROM key_packages WHERE owner = ?", owner.publicKey).one().total as number,
  );
}

test("one taker cannot drain a member: taking stops at the limit and the rest stay", async () => {
  const owner = await addMember(community);
  const taker = await addMember(community);
  const other = await addMember(community);
  const total = KEY_PACKAGE_TAKES_PER_HOUR + 5;
  await upload(owner, { keyPackages: Array.from({ length: total }, () => "QQ") });

  for (let taken = 0; taken < KEY_PACKAGE_TAKES_PER_HOUR; taken++) {
    expect((await take(owner, taker)).status).toBe(200);
  }
  const refused = await take(owner, taker);
  expect(refused.status).toBe(429);
  expect(await bodyOf(refused)).toEqual({ error: expect.any(String) });
  expect(await storedFor(owner)).toBe(5);

  // The limit is per taker and per target.
  expect((await take(owner, other)).status).toBe(200);
  expect((await take(other, taker)).status).toBe(404);
});

test("a holder of the delivery token is limited too", async () => {
  const owner = await addMember(community);
  await upload(owner, { keyPackages: Array.from({ length: KEY_PACKAGE_TAKES_PER_HOUR + 1 }, () => "QQ") });
  const path = community.path(`/members/${owner.publicKey}/key-package`);
  const asStranger = () => send("POST", path, { headers: { "Delivery-Token": owner.deliveryToken } });
  for (let taken = 0; taken < KEY_PACKAGE_TAKES_PER_HOUR; taken++) {
    expect((await asStranger()).status).toBe(200);
  }
  expect((await asStranger()).status).toBe(429);
});

test("the last-resort package is handed out again and again once the ordinary ones are used", async () => {
  const owner = await addMember(community);
  const taker = await addMember(community);
  expect((await upload(owner, { keyPackages: ["b3JkaW5hcnk"], lastResort: "bGFzdA" })).status).toBe(201);

  expect(await bodyOf(await take(owner, taker))).toEqual({ keyPackage: "b3JkaW5hcnk" });
  for (let taken = 1; taken < KEY_PACKAGE_TAKES_PER_HOUR; taken++) {
    expect(await bodyOf(await take(owner, taker))).toEqual({ keyPackage: "bGFzdA" });
  }
  // Still limited, but not emptied.
  expect((await take(owner, taker)).status).toBe(429);
});

test("a new last-resort package replaces the old one, and can be sent alone", async () => {
  const owner = await addMember(community);
  const taker = await addMember(community);
  expect((await upload(owner, { lastResort: "b2xk" })).status).toBe(201);
  expect((await upload(owner, { lastResort: "bmV3" })).status).toBe(201);
  expect(await bodyOf(await take(owner, taker))).toEqual({ keyPackage: "bmV3" });
});

test("an upload with neither list nor last-resort package, or a bad last-resort package, is refused", async () => {
  const owner = await addMember(community);
  expect((await upload(owner, {})).status).toBe(400);
  expect((await upload(owner, { lastResort: "not base64url!" })).status).toBe(400);
  expect((await upload(owner, { lastResort: "A".repeat(8193) })).status).toBe(400);
});

test("removing a member forgets their last-resort package", async () => {
  const owner = await addMember(community);
  const taker = await addMember(community);
  await upload(owner, { lastResort: "bGFzdA" });
  await send("POST", community.path(`/members/${owner.publicKey}/remove`), { as: community.admin });
  expect((await take(owner, taker)).status).toBe(404);
  const left = await runInDurableObject(env.COMMUNITY.getByName(community.id), (_instance, state) =>
    state.storage.sql.exec("SELECT count(*) AS total FROM last_resort_key_packages").one().total,
  );
  expect(left).toBe(0);
});
