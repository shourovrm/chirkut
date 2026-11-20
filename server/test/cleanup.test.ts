import { env, runDurableObjectAlarm, runInDurableObject } from "cloudflare:test";
import { beforeEach, expect, test } from "vitest";
import { type TestCommunity, addMember, bodyOf, deliveryRequest, send, startCommunity } from "./helpers";

const DAY = 24 * 60 * 60 * 1000;

let community: TestCommunity;
beforeEach(async () => {
  community = await startCommunity();
});

function inside<T>(work: (sql: SqlStorage, state: DurableObjectState) => T | Promise<T>): Promise<T> {
  return runInDurableObject(env.COMMUNITY.getByName(community.id), (_instance, state) => work(state.storage.sql, state));
}

test("a delivery or an upload schedules the clean-up alarm", async () => {
  const member = await addMember(community);
  expect(await inside((_sql, state) => state.storage.getAlarm())).toBeNull();
  await deliveryRequest(community, member, "hello");
  expect(await inside((_sql, state) => state.storage.getAlarm())).not.toBeNull();
});

test("the alarm deletes messages and files older than 30 days and keeps newer ones", async () => {
  const member = await addMember(community);
  await deliveryRequest(community, member, "fresh");
  const upload = await send("POST", community.path("/files"), { as: member, body: new Uint8Array(10) });
  const freshFile = (await bodyOf<{ id: string }>(upload)).id;

  await inside((sql) => {
    const old = Date.now() - 31 * DAY;
    sql.exec("INSERT INTO messages (recipient, body, received_at) VALUES (?, x'00', ?)", member.publicKey, old);
    sql.exec("INSERT INTO files (id, created_at) VALUES ('old-file', ?)", old);
    sql.exec("INSERT INTO file_chunks (file_id, seq, data) VALUES ('old-file', 0, x'00')");
  });
  expect(await runDurableObjectAlarm(env.COMMUNITY.getByName(community.id))).toBe(true);

  const remaining = await inside((sql) => ({
    messages: sql.exec("SELECT count(*) AS total FROM messages").one().total,
    oldFiles: sql.exec("SELECT count(*) AS total FROM files WHERE id = 'old-file'").one().total,
    oldChunks: sql.exec("SELECT count(*) AS total FROM file_chunks WHERE file_id = 'old-file'").one().total,
  }));
  expect(remaining).toEqual({ messages: 1, oldFiles: 0, oldChunks: 0 });
  expect((await send("GET", community.path(`/files/${freshFile}`))).status).toBe(200);
  // Data is left, so the alarm sets itself again.
  expect(await inside((_sql, state) => state.storage.getAlarm())).not.toBeNull();
});

test("the alarm stops rescheduling when nothing is left to expire", async () => {
  const member = await addMember(community);
  await deliveryRequest(community, member, "gone");
  const { messages } = await bodyOf<{ messages: { id: number }[] }>(await send("GET", community.path("/mailbox"), { as: member }));
  await send("POST", community.path("/mailbox/ack"), { as: member, body: { ids: messages.map((entry) => entry.id) } });
  await runDurableObjectAlarm(env.COMMUNITY.getByName(community.id));
  expect(await inside((_sql, state) => state.storage.getAlarm())).toBeNull();
});

test("a used invite and a taken key package are gone at once", async () => {
  const member = await addMember(community);
  await send("POST", community.path("/key-packages"), { as: member, body: { keyPackages: ["QQ"] } });
  await send("POST", community.path(`/members/${member.publicKey}/key-package`), { as: community.admin });
  const left = await inside((sql) => ({
    invites: sql.exec("SELECT count(*) AS total FROM meta WHERE name = 'invite_hash'").one().total,
    packages: sql.exec("SELECT count(*) AS total FROM key_packages").one().total,
  }));
  expect(left).toEqual({ invites: 0, packages: 0 });
});
