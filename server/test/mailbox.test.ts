import { runInDurableObject, env } from "cloudflare:test";
import { beforeEach, expect, test } from "vitest";
import { toBase64Url } from "../src/lib/bytes";
import { type TestCommunity, addMember, bodyOf, deliveryRequest, newPerson, send, startCommunity } from "./helpers";

interface Mailbox {
  messages: { id: number; message: string; receivedAt: number }[];
}

let community: TestCommunity;
beforeEach(async () => {
  community = await startCommunity();
});

async function mailboxOf(person: Awaited<ReturnType<typeof newPerson>>): Promise<Mailbox> {
  return bodyOf<Mailbox>(await send("GET", community.path("/mailbox"), { as: person }));
}

test("a message left with the delivery token reaches the mailbox, oldest first", async () => {
  const member = await addMember(community);
  expect((await deliveryRequest(community, member, "one")).status).toBe(201);
  expect((await deliveryRequest(community, member, "two")).status).toBe(201);
  const { messages } = await mailboxOf(member);
  expect(messages.map((entry) => entry.message)).toEqual([toBase64Url(new TextEncoder().encode("one")), toBase64Url(new TextEncoder().encode("two"))]);
  expect(messages[0].id).toBeLessThan(messages[1].id);
});

test("sending needs no signature, and the server stores nothing that names the sender", async () => {
  const member = await addMember(community);
  await deliveryRequest(community, member, "sealed");
  const stub = env.COMMUNITY.getByName(community.id);
  const columns = await runInDurableObject(stub, (_instance, state) =>
    state.storage.sql.exec("SELECT * FROM messages").columnNames,
  );
  expect(columns).toEqual(["id", "recipient", "body", "received_at"]);
});

test("a wrong, missing or malformed delivery token is refused", async () => {
  const member = await addMember(community);
  const stranger = await newPerson();
  expect((await deliveryRequest(community, member, "x", stranger.deliveryToken)).status).toBe(403);
  expect((await deliveryRequest(community, member, "x", "short")).status).toBe(403);
  const noToken = await send("POST", community.path(`/mailboxes/${member.publicKey}`), { body: { message: "AAAA" } });
  expect(noToken.status).toBe(403);
  expect((await mailboxOf(member)).messages).toEqual([]);
});

test("a delivery to someone who is not a member gets the same refusal", async () => {
  const stranger = await newPerson();
  expect((await deliveryRequest(community, stranger, "x")).status).toBe(403);
});

test("a person who has not yet registered a delivery token cannot receive", async () => {
  const response = await send("POST", community.path(`/mailboxes/${community.admin.publicKey}`), {
    headers: { "Delivery-Token": "A".repeat(43) },
    body: { message: "AAAA" },
  });
  expect(response.status).toBe(403);
});

test("a message of 256 KB is accepted and one byte more is refused", async () => {
  const member = await addMember(community);
  expect((await deliveryRequest(community, member, new Uint8Array(256 * 1024))).status).toBe(201);
  const tooBig = await deliveryRequest(community, member, new Uint8Array(256 * 1024 + 1));
  expect(tooBig.status).toBe(413);
  expect(await bodyOf(tooBig)).toEqual({ error: expect.any(String) });
});

test("a body that is not a JSON message is refused", async () => {
  const member = await addMember(community);
  const response = await send("POST", community.path(`/mailboxes/${member.publicKey}`), {
    headers: { "Delivery-Token": member.deliveryToken },
    body: { message: "not base64url!" },
  });
  expect(response.status).toBe(400);
});

test("a mailbox accepts 120 messages a minute and refuses the 121st", async () => {
  const member = await addMember(community);
  const other = await addMember(community);
  for (let i = 0; i < 120; i++) {
    expect((await deliveryRequest(community, member, "m")).status).toBe(201);
  }
  const refused = await deliveryRequest(community, member, "m");
  expect(refused.status).toBe(429);
  expect(await bodyOf(refused)).toEqual({ error: expect.any(String) });
  // The limit is per mailbox.
  expect((await deliveryRequest(community, other, "m")).status).toBe(201);
});

test("acknowledging deletes the named messages, only from the caller's mailbox", async () => {
  const member = await addMember(community);
  const other = await addMember(community);
  await deliveryRequest(community, member, "a");
  await deliveryRequest(community, member, "b");
  await deliveryRequest(community, other, "c");
  const { messages } = await mailboxOf(member);
  const otherId = (await mailboxOf(other)).messages[0].id;

  const ack = await send("POST", community.path("/mailbox/ack"), { as: member, body: { ids: [messages[0].id, otherId] } });
  expect(await bodyOf(ack)).toEqual({ deleted: 1 });
  expect((await mailboxOf(member)).messages.map((entry) => entry.id)).toEqual([messages[1].id]);
  expect((await mailboxOf(other)).messages).toHaveLength(1);
});

test("ack refuses bad ids", async () => {
  const member = await addMember(community);
  expect((await send("POST", community.path("/mailbox/ack"), { as: member, body: { ids: [] } })).status).toBe(400);
  expect((await send("POST", community.path("/mailbox/ack"), { as: member, body: { ids: ["1; DROP TABLE messages"] } })).status).toBe(400);
  expect((await send("POST", community.path("/mailbox/ack"), { as: member, body: { ids: Array.from({ length: 101 }, (_, i) => i) } })).status).toBe(400);
});

test("reading and acknowledging need a signed member", async () => {
  expect((await send("GET", community.path("/mailbox"))).status).toBe(401);
  expect((await send("POST", community.path("/mailbox/ack"), { body: { ids: [1] } })).status).toBe(401);
});

test("removing a member deletes their mailbox", async () => {
  const member = await addMember(community);
  await deliveryRequest(community, member, "a");
  await send("POST", community.path(`/members/${member.publicKey}/remove`), { as: community.admin });
  const count = await runInDurableObject(env.COMMUNITY.getByName(community.id), (_instance, state) =>
    state.storage.sql.exec("SELECT count(*) AS total FROM messages").one().total,
  );
  expect(count).toBe(0);
});
