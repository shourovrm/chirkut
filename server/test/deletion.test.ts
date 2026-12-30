import { SELF, env, runDurableObjectAlarm, runInDurableObject } from "cloudflare:test";
import { expect, test } from "vitest";
import { ORIGIN, PROFILE, type Person, type TestCommunity, addMember, bodyOf, deliveryRequest, newPerson, send, signRecord } from "./helpers";

// One Setup object serves the whole file; every test makes its own communities.

const OWNER_CODE = "owner-code-for-tests";
const DAY = 24 * 60 * 60 * 1000;
const ELSEWHERE = `https://backup.test/c/${"B".repeat(22)}`;

interface Listed {
  id: string;
  name: string;
  members: number;
  isCopy: boolean;
  deletesAt?: number;
  copyAskedBy?: string;
}

interface Members {
  members: { key: string; role: string; profile: string }[];
  records: object[];
  deletion?: { at: number; by?: string };
  copyAskedBy?: string;
}

function ownerRequest(method: string, path: string, body?: object, code = OWNER_CODE) {
  const headers = { Authorization: `Bearer ${code}`, "CF-Connecting-IP": "203.0.113.9" };
  return SELF.fetch(ORIGIN + path, { method, headers, body: body && JSON.stringify(body) });
}

// Registered in the Setup list, as a community made through a setup link is.
async function listedCommunity(name = "Lane 5"): Promise<TestCommunity> {
  const { code } = await bodyOf<{ code: string }>(await ownerRequest("POST", "/owner/setup-code"));
  const admin = await newPerson();
  const created = await send("POST", "/setup", { body: { code, name, adminKey: admin.publicKey, profile: PROFILE } });
  const { community: id } = await bodyOf<{ community: string }>(created);
  return { id, admin, path: (rest) => `/c/${id}${rest}` };
}

async function remove(community: TestCommunity, body: object = {}) {
  const response = await ownerRequest("POST", `/owner/communities/${community.id}/delete`, body);
  return bodyOf<{ deletesAt?: number; deleted?: boolean }>(response);
}

async function ownerList(): Promise<Listed[]> {
  return (await bodyOf<{ communities: Listed[] }>(await ownerRequest("GET", "/owner/communities"))).communities;
}

async function ownerEntry(community: TestCommunity): Promise<Listed | undefined> {
  return (await ownerList()).find((entry) => entry.id === community.id);
}

async function membersSeenBy(community: TestCommunity, as: Person): Promise<Members> {
  return bodyOf<Members>(await send("GET", community.path("/members"), { as }));
}

function inside<T>(community: TestCommunity, work: (sql: SqlStorage, state: DurableObjectState) => T | Promise<T>): Promise<T> {
  return runInDurableObject(env.COMMUNITY.getByName(community.id), (_instance, state) => work(state.storage.sql, state));
}

async function startRecords(community: TestCommunity): Promise<void> {
  const founder = community.admin;
  const record = await signRecord(community.id, founder, { seq: 0, action: "make-admin", subject: founder.publicKey });
  await send("POST", community.path("/records"), { as: founder, body: { record } });
}

async function promote(community: TestCommunity, person: Person): Promise<void> {
  await send("POST", community.path(`/members/${person.publicKey}/role`), { as: community.admin, body: { role: "admin" } });
}

async function nameBackup(community: TestCommunity, address: string): Promise<void> {
  const founder = community.admin;
  await send("POST", community.path("/backup-requests"), { as: founder, body: { address } });
  await env.COMMUNITY.getByName(community.id).answerBackup(true);
  const record = await signRecord(community.id, founder, { seq: 1, action: "add-backup", subject: founder.publicKey, data: address });
  expect((await send("POST", community.path("/records"), { as: founder, body: { record } })).status).toBe(201);
}

test("a deletion is planned a week ahead, shows to everyone and a second one keeps the date", async () => {
  const community = await listedCommunity();
  const member = await addMember(community);
  const { deletesAt = 0 } = await remove(community, { by: community.admin.publicKey });
  expect(deletesAt).toBeGreaterThan(Date.now() + 6 * DAY);
  expect((await remove(community)).deletesAt).toBe(deletesAt);
  expect((await membersSeenBy(community, member)).deletion).toEqual({ at: deletesAt, by: community.admin.publicKey });
  expect(await ownerEntry(community)).toEqual({ id: community.id, name: "Lane 5", members: 2, isCopy: false, deletesAt });
});

test("who deletes is left out when they are not a member", async () => {
  const community = await listedCommunity();
  const member = await addMember(community);
  const { deletesAt } = await remove(community, { by: (await newPerson()).publicKey });
  expect((await membersSeenBy(community, member)).deletion).toEqual({ at: deletesAt });
});

test("keeping the community cancels the deletion, even when its alarm still rings", async () => {
  const community = await listedCommunity();
  await addMember(community);
  await remove(community);
  expect((await ownerRequest("POST", `/owner/communities/${community.id}/keep`)).status).toBe(200);
  expect((await membersSeenBy(community, community.admin)).deletion).toBeUndefined();
  await runDurableObjectAlarm(env.COMMUNITY.getByName(community.id));
  expect((await send("GET", community.path("/members"), { as: community.admin })).status).toBe(200);
});

test("a community nobody else is in is deleted at once and answers 410", async () => {
  const community = await listedCommunity();
  expect(await remove(community)).toEqual({ deleted: true });
  expect((await send("GET", community.path("/members"), { as: community.admin })).status).toBe(410);
  expect((await send("GET", community.path(""))).status).toBe(410);
  expect(await ownerEntry(community)).toBeUndefined();
  expect((await send("GET", `/c/${"z".repeat(22)}/members`, { as: community.admin })).status).toBe(404);
});

test("a community with a backup home elsewhere is deleted at once", async () => {
  const community = await listedCommunity();
  const second = await addMember(community);
  await startRecords(community);
  await promote(community, second);
  await nameBackup(community, ELSEWHERE);
  expect(await remove(community)).toEqual({ deleted: true });
});

test("a copy nobody moved to is deleted at once; one that may be in use gets the week", async () => {
  const unused = await listedCommunity();
  await addMember(unused);
  await inside(unused, (sql) => sql.exec("INSERT INTO meta (name, value) VALUES ('origin_id', ?)", "O".repeat(22)));
  expect((await ownerEntry(unused))?.isCopy).toBe(true);
  expect(await remove(unused)).toEqual({ deleted: true });

  const used = await listedCommunity();
  await addMember(used);
  await inside(used, (sql) => {
    sql.exec("INSERT INTO meta (name, value) VALUES ('origin_id', ?)", "O".repeat(22));
    sql.exec(
      "INSERT INTO admin_records (seq, action, subject, signer, data, signature) VALUES (0, 'add-backup', 'a', 'a', ?, 's')",
      `${ORIGIN}/c/${used.id}`,
    );
  });
  expect((await remove(used)).deletesAt).toBeDefined();
});

test("when the time comes the alarm deletes the community and takes it off the list", async () => {
  const community = await listedCommunity();
  await addMember(community);
  await remove(community);
  // Nothing to clean up, and still an alarm is set.
  expect(await inside(community, (_sql, state) => state.storage.getAlarm())).not.toBeNull();
  await inside(community, (sql) => sql.exec("UPDATE meta SET value = ? WHERE name = 'deletes_at'", String(Date.now() - 1)));
  expect(await runDurableObjectAlarm(env.COMMUNITY.getByName(community.id))).toBe(true);
  expect((await send("GET", community.path("/members"), { as: community.admin })).status).toBe(410);
  expect(await ownerEntry(community)).toBeUndefined();
});

test("a planned deletion does not hold back the clean-up", async () => {
  const community = await listedCommunity();
  const member = await addMember(community);
  await remove(community);
  await deliveryRequest(community, member, "hello");
  const alarm = await inside(community, (_sql, state) => state.storage.getAlarm());
  expect(alarm).toBeLessThanOrEqual(Date.now() + DAY);

  expect(await runDurableObjectAlarm(env.COMMUNITY.getByName(community.id))).toBe(true);
  // The message is still there, so the next clean-up comes before the deletion.
  expect(await inside(community, (_sql, state) => state.storage.getAlarm())).toBeLessThanOrEqual(Date.now() + DAY);
});

test("while a deletion is planned one admin may ask for a backup and is approved at once", async () => {
  const community = await listedCommunity();
  const member = await addMember(community);
  await startRecords(community);
  const ask = () => send("POST", community.path("/backup-requests"), { as: community.admin, body: { address: ELSEWHERE } });
  expect((await ask()).status).toBe(409);
  await remove(community);
  const answer = await ask();
  expect(answer.status).toBe(202);
  expect(await bodyOf(answer)).toEqual({ status: "approved" });
  expect(await bodyOf(await send("GET", community.path("/backup"), { as: member }))).toEqual({ status: "approved", address: ELSEWHERE });
});

test("only admins and the owner see who waits for a backup, and the owner answers", async () => {
  const community = await listedCommunity();
  const second = await addMember(community);
  const member = await addMember(community);
  // The records start while there is one admin.
  await startRecords(community);
  await promote(community, second);
  await send("POST", community.path("/backup-requests"), { as: community.admin, body: { address: ELSEWHERE } });

  expect((await membersSeenBy(community, second)).copyAskedBy).toBe(community.admin.publicKey);
  expect((await membersSeenBy(community, member)).copyAskedBy).toBeUndefined();
  expect((await ownerEntry(community))?.copyAskedBy).toBe(community.admin.publicKey);

  const answer = (approve: boolean) => ownerRequest("POST", `/owner/communities/${community.id}/backup`, { approve });
  expect((await answer(true)).status).toBe(200);
  expect((await ownerEntry(community))?.copyAskedBy).toBeUndefined();
  expect((await answer(true)).status).toBe(404);
});

test("the owner requests of the app need the owner code", async () => {
  const community = await listedCommunity();
  expect((await ownerRequest("GET", "/owner/communities", undefined, "wrong")).status).toBe(403);
  expect((await ownerRequest("POST", `/owner/communities/${community.id}/delete`, {}, "wrong")).status).toBe(403);
  expect((await ownerRequest("POST", `/owner/communities/${"z".repeat(22)}/delete`, {})).status).toBe(404);
  // A right code clears the count, so later tests are not limited.
  expect((await ownerRequest("GET", "/owner/communities")).status).toBe(200);
});
