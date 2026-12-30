import { env } from "cloudflare:test";
import { expect, test } from "vitest";
import { type Person, type TestCommunity, addMember, bodyOf, send, signRecord, startCommunity } from "./helpers";

interface Listing {
  members: { key: string; role: string; profile: string }[];
  records: { seq: number; action: string }[];
}

async function listing(community: TestCommunity, as: Person): Promise<Listing> {
  return bodyOf<Listing>(await send("GET", community.path("/members"), { as }));
}

async function post(community: TestCommunity, path: string, as: Person, body: object): Promise<Response> {
  return send("POST", community.path(path), { as, body });
}

// A community with records, a second admin and one more member. Returns the founder first.
async function withTwoAdmins() {
  const community = await startCommunity();
  const founder = community.admin;
  await post(community, "/records", founder, {
    record: await signRecord(community.id, founder, { seq: 0, action: "make-admin", subject: founder.publicKey }),
  });
  const second = await addMember(community);
  const promote = await signRecord(community.id, founder, { seq: 1, action: "make-admin", subject: second.publicKey });
  await post(community, `/members/${second.publicKey}/role`, founder, { role: "admin", record: promote });
  return { community, founder, second };
}

test("another admin cannot remove or demote the founder, who can still step down", async () => {
  const { community, founder, second } = await withTwoAdmins();
  const demote = await signRecord(community.id, second, { seq: 2, action: "remove-admin", subject: founder.publicKey });
  expect((await post(community, `/members/${founder.publicKey}/role`, second, { role: "member", record: demote })).status).toBe(403);
  const remove = await signRecord(community.id, second, { seq: 2, action: "remove", subject: founder.publicKey });
  expect((await post(community, `/members/${founder.publicKey}/remove`, second, { record: remove })).status).toBe(403);
  const own = await signRecord(community.id, founder, { seq: 2, action: "remove-admin", subject: founder.publicKey });
  expect((await post(community, `/members/${founder.publicKey}/role`, founder, { role: "member", record: own })).status).toBe(200);
});

test("a community with several admins and no records is taken up by one bootstrap record", async () => {
  const community = await startCommunity();
  const second = await addMember(community);
  await post(community, `/members/${second.publicKey}/role`, community.admin, { role: "admin" });
  const keys = [community.admin.publicKey, second.publicKey].join(",");
  const stranger = await signRecord(community.id, second, { seq: 0, action: "bootstrap", subject: second.publicKey, data: `${community.admin.publicKey}|` });
  expect((await post(community, "/records", second, { record: stranger })).status).toBe(400);
  const record = await signRecord(community.id, second, { seq: 0, action: "bootstrap", subject: second.publicKey, data: `${keys}|${keys}` });
  expect((await post(community, "/records", second, { record })).status).toBe(201);
  expect((await post(community, "/records", second, { record })).status).toBe(409);
  expect((await listing(community, second)).records.map((stored) => stored.action)).toEqual(["bootstrap"]);
});

test("a backup needs two admins, an admin to ask and the owner's yes before its record is kept", async () => {
  const lone = await startCommunity();
  const address = `https://backup.test/c/${"B".repeat(22)}`;
  expect((await post(lone, "/backup-requests", lone.admin, { address })).status).toBe(409);

  const { community, founder, second } = await withTwoAdmins();
  const member = await addMember(community);
  expect((await post(community, "/backup-requests", member, { address })).status).toBe(403);
  expect((await post(community, "/backup-requests", founder, { address: "http://backup.test" })).status).toBe(400);
  expect((await post(community, "/backup-requests", founder, { address })).status).toBe(202);

  const record = await signRecord(community.id, second, { seq: 2, action: "add-backup", subject: second.publicKey, data: address });
  expect((await post(community, "/records", second, { record })).status).toBe(403);
  expect(await env.COMMUNITY.getByName(community.id).backupRequest()).toEqual({ address, by: founder.publicKey });

  await env.COMMUNITY.getByName(community.id).answerBackup(true);
  expect((await bodyOf(await send("GET", community.path("/backup"), { as: second })))).toEqual({ status: "approved", address });
  const other = await signRecord(community.id, second, { seq: 2, action: "add-backup", subject: second.publicKey, data: "https://elsewhere.test/c/" + "C".repeat(22) });
  expect((await post(community, "/records", second, { record: other })).status).toBe(403);
  expect((await post(community, "/records", second, { record })).status).toBe(201);
  // The yes is used up by the record.
  expect((await post(community, "/records", second, { record })).status).toBe(403);
});

test("a declined backup is never approved", async () => {
  const { community, founder, second } = await withTwoAdmins();
  const address = `https://backup.test/c/${"B".repeat(22)}`;
  await post(community, "/backup-requests", founder, { address });
  await env.COMMUNITY.getByName(community.id).answerBackup(false);
  expect(await bodyOf(await send("GET", community.path("/backup"), { as: second }))).toEqual({ status: "none" });
  const record = await signRecord(community.id, second, { seq: 2, action: "add-backup", subject: second.publicKey, data: address });
  expect((await post(community, "/records", second, { record })).status).toBe(403);
});

test("the backup holds the same members and records after a mirror, and keeps them in step", async () => {
  const { community, founder, second } = await withTwoAdmins();
  const backup = await startCommunity();
  const main = await listing(community, founder);
  const sent = { community: community.id, members: main.members, records: main.records };
  // The backup's own first admin is not in the list, so the mirror would lock them out.
  expect((await post(backup, "/mirror", backup.admin, sent)).status).toBe(409);

  const members = [{ key: backup.admin.publicKey, role: "admin", profile: "cHJvZmlsZQ" }, ...main.members];
  expect((await post(backup, "/mirror", backup.admin, { ...sent, members })).status).toBe(200);
  // Whoever joins at the copy has to know the id the records are signed for.
  expect(await bodyOf(await send("GET", backup.path("")))).toMatchObject({ community: community.id });
  const copy = await listing(backup, backup.admin);
  expect(copy.records).toEqual(main.records);
  expect(new Set(copy.members.map((listed) => listed.key))).toEqual(new Set(members.map((listed) => listed.key)));

  const next = await signRecord(community.id, founder, { seq: 2, action: "approve", subject: second.publicKey });
  expect((await post(backup, "/mirror", backup.admin, { ...sent, members, records: [...main.records, next] })).status).toBe(200);
  expect((await listing(backup, second)).records).toHaveLength(3);
});

test("a mirror with a forged record, a rewritten history or a shorter list is refused", async () => {
  const { community, founder } = await withTwoAdmins();
  const backup = await startCommunity();
  const main = await listing(community, founder);
  const members = [{ key: backup.admin.publicKey, role: "admin", profile: "cHJvZmlsZQ" }, ...main.members];
  const forged = main.records.map((record, index) => (index === 1 ? { ...record, subject: backup.admin.publicKey } : record));
  expect((await post(backup, "/mirror", backup.admin, { community: community.id, members, records: forged })).status).toBe(409);
  expect((await post(backup, "/mirror", backup.admin, { community: community.id, members, records: main.records })).status).toBe(200);
  expect((await post(backup, "/mirror", backup.admin, { community: community.id, members, records: main.records.slice(0, 1) })).status).toBe(409);
  const other = await signRecord("D".repeat(22), founder, { seq: 0, action: "make-admin", subject: founder.publicKey });
  expect((await post(backup, "/mirror", backup.admin, { community: "D".repeat(22), members, records: [other] })).status).toBe(409);
});
