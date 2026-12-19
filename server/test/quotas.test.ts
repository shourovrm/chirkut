import { env, runDurableObjectAlarm, runInDurableObject } from "cloudflare:test";
import { beforeEach, expect, test } from "vitest";
import {
  FILES_PER_COMMUNITY_MAX_BYTES,
  FILES_PER_MEMBER_MAX_BYTES,
  MAILBOX_COMMUNITY_MAX_MESSAGES,
  MAILBOX_MAX_MESSAGES,
} from "../src/lib/limits";
import { type TestCommunity, addMember, bodyOf, deliveryRequest, send, startCommunity } from "./helpers";

let community: TestCommunity;
beforeEach(async () => {
  community = await startCommunity();
});

function inside<T>(work: (sql: SqlStorage) => T): Promise<T> {
  return runInDurableObject(env.COMMUNITY.getByName(community.id), (_instance, state) => work(state.storage.sql));
}

// Writes straight to the tables: sending this many through the routes would hit the rate limit.
function fillMailbox(recipient: string, messages: number) {
  return inside((sql) =>
    sql.exec(
      `WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM n WHERE i < ?)
       INSERT INTO messages (recipient, body, received_at) SELECT ?, zeroblob(1), ? FROM n`,
      messages,
      recipient,
      Date.now(),
    ),
  );
}

function recordUpload(owner: string, size: number) {
  return inside((sql) => sql.exec("INSERT INTO file_owners (file_id, owner, size) VALUES (?, ?, ?)", `seed-${owner}-${size}`, owner, size));
}

function upload(member: Awaited<ReturnType<typeof addMember>>, bytes = 20) {
  return send("POST", community.path("/files"), { as: member, body: new Uint8Array(bytes) });
}

test("a full mailbox refuses new messages with 429 while other mailboxes still work", async () => {
  const full = await addMember(community);
  const other = await addMember(community);
  await fillMailbox(full.publicKey, MAILBOX_MAX_MESSAGES);

  const refused = await deliveryRequest(community, full, "one too many");
  expect(refused.status).toBe(429);
  expect(await bodyOf(refused)).toEqual({ error: expect.any(String) });
  expect((await deliveryRequest(community, other, "fine")).status).toBe(201);

  // Reading and acknowledging frees room.
  const { messages } = await bodyOf<{ messages: { id: number }[] }>(await send("GET", community.path("/mailbox"), { as: full }));
  await send("POST", community.path("/mailbox/ack"), { as: full, body: { ids: messages.map((message) => message.id) } });
  expect((await deliveryRequest(community, full, "room again")).status).toBe(201);
});

test("a community whose mailboxes hold too many messages in all refuses more with 429", async () => {
  const member = await addMember(community);
  await fillMailbox("someone-else", MAILBOX_COMMUNITY_MAX_MESSAGES);
  const refused = await deliveryRequest(community, member, "no room");
  expect(refused.status).toBe(429);
});

test("a member over the file quota is refused with 413 while another member can upload", async () => {
  const greedy = await addMember(community);
  const other = await addMember(community);
  await recordUpload(greedy.publicKey, FILES_PER_MEMBER_MAX_BYTES - 10);

  const refused = await upload(greedy);
  expect(refused.status).toBe(413);
  expect(await bodyOf(refused)).toEqual({ error: expect.any(String) });
  expect((await upload(greedy, 10)).status).toBe(201);
  expect((await upload(other)).status).toBe(201);
});

test("a community whose files fill its quota refuses every member with 413", async () => {
  const member = await addMember(community);
  await recordUpload("many-members", FILES_PER_COMMUNITY_MAX_BYTES - 10);
  expect((await upload(member)).status).toBe(413);
  expect((await upload(member, 10)).status).toBe(201);
});

test("an uploaded file counts against its member, and the alarm frees the quota of expired files", async () => {
  const member = await addMember(community);
  const stored = await upload(member, 1000);
  const { id } = await bodyOf<{ id: string }>(stored);
  expect(await inside((sql) => sql.exec("SELECT size FROM file_owners WHERE file_id = ? AND owner = ?", id, member.publicKey).one().size)).toBe(1000);

  await inside((sql) => sql.exec("UPDATE files SET created_at = ? WHERE id = ?", Date.now() - 31 * 24 * 60 * 60 * 1000, id));
  expect(await runDurableObjectAlarm(env.COMMUNITY.getByName(community.id))).toBe(true);
  expect(await inside((sql) => sql.exec("SELECT count(*) AS total FROM file_owners").one().total)).toBe(0);
});
