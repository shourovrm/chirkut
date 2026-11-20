import { beforeEach, expect, test } from "vitest";
import { type TestCommunity, addMember, bodyOf, newPerson, send, startCommunity } from "./helpers";

let community: TestCommunity;
beforeEach(async () => {
  community = await startCommunity();
});

function upload(person: Awaited<ReturnType<typeof newPerson>>, keyPackages: string[]) {
  return send("POST", community.path("/key-packages"), { as: person, body: { keyPackages } });
}

test("a member uploads packages and another member takes each one once", async () => {
  const owner = await addMember(community);
  const taker = await addMember(community);
  expect((await upload(owner, ["Zmlyc3Q", "c2Vjb25k"])).status).toBe(201);

  const path = community.path(`/members/${owner.publicKey}/key-package`);
  expect(await bodyOf(await send("POST", path, { as: taker }))).toEqual({ keyPackage: "Zmlyc3Q" });
  expect(await bodyOf(await send("POST", path, { as: taker }))).toEqual({ keyPackage: "c2Vjb25k" });
  const empty = await send("POST", path, { as: taker });
  expect(empty.status).toBe(404);
});

test("a holder of the delivery token takes a package without signing", async () => {
  const owner = await addMember(community);
  await upload(owner, ["Zmlyc3Q"]);
  const path = community.path(`/members/${owner.publicKey}/key-package`);
  const response = await send("POST", path, { headers: { "Delivery-Token": owner.deliveryToken } });
  expect(await bodyOf(response)).toEqual({ keyPackage: "Zmlyc3Q" });
});

test("neither a signature nor the right token is refused", async () => {
  const owner = await addMember(community);
  const stranger = await newPerson();
  await upload(owner, ["Zmlyc3Q"]);
  const path = community.path(`/members/${owner.publicKey}/key-package`);
  expect((await send("POST", path)).status).toBe(403);
  expect((await send("POST", path, { headers: { "Delivery-Token": stranger.deliveryToken } })).status).toBe(403);
  expect((await send("POST", path, { as: stranger })).status).toBe(403);
  // Nothing was taken by the refused requests.
  expect((await send("POST", path, { as: owner })).status).toBe(200);
});

test("only a member uploads packages, with valid and limited input", async () => {
  const owner = await addMember(community);
  expect((await upload(await newPerson(), ["Zmlyc3Q"])).status).toBe(403);
  expect((await upload(owner, [])).status).toBe(400);
  expect((await upload(owner, ["not base64url!"])).status).toBe(400);
  expect((await upload(owner, ["A".repeat(8193)])).status).toBe(400);
  expect((await upload(owner, Array.from({ length: 100 }, () => "QQ"))).status).toBe(201);
  expect((await upload(owner, ["QQ"])).status).toBe(409);
});

test("taking from a member who does not exist is a 404 for a member", async () => {
  const asker = await addMember(community);
  const stranger = await newPerson();
  const response = await send("POST", community.path(`/members/${stranger.publicKey}/key-package`), { as: asker });
  expect(response.status).toBe(404);
});
