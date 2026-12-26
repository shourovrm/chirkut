import { expect, test } from "vitest";
import { type Person, type TestCommunity, addMember, bodyOf, send, signRecord, startCommunity } from "./helpers";

function rename(community: TestCommunity, person: Person, name: string): Promise<Response> {
  return send("PUT", community.path("/name"), { as: person, body: { name } });
}

test("only the founder renames a community", async () => {
  const community = await startCommunity();
  const member = await addMember(community);
  const founder = community.admin;
  const record = await signRecord(community.id, founder, { seq: 0, action: "make-admin", subject: founder.publicKey });
  await send("POST", community.path("/records"), { as: founder, body: { record } });

  expect((await rename(community, member, "Taken over")).status).toBe(403);
  await send("POST", community.path(`/members/${member.publicKey}/role`), { as: founder, body: { role: "admin" } });
  expect((await rename(community, member, "Taken over")).status).toBe(403);
  expect((await rename(community, founder, "Our street")).status).toBe(200);

  expect(await bodyOf(await send("GET", community.path("")))).toMatchObject({ name: "Our street" });
});

test("a name that is empty or too long is refused", async () => {
  const community = await startCommunity();
  expect((await rename(community, community.admin, "")).status).toBe(400);
  expect((await rename(community, community.admin, "n".repeat(101))).status).toBe(400);
});
