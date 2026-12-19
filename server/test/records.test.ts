import { expect, test } from "vitest";
import { toBase64Url } from "../src/lib/bytes";
import { type Person, type TestCommunity, addMember, bodyOf, newPerson, send, startCommunity, PROFILE } from "./helpers";

interface Decision {
  seq: number;
  action: string;
  subject: string;
  data?: string;
}

interface Wire {
  seq: number;
  action: string;
  subject: string;
  signer: string;
  data?: string;
  signature: string;
}

// Signs the text the phones sign: see recordText in src/community/records.ts.
async function signRecord(community: TestCommunity, signer: Person, decision: Decision): Promise<Wire> {
  const { seq, action, subject, data = "" } = decision;
  const text = `chirkut-admin-record\n${community.id}\n${seq}\n${action}\n${subject}\n${signer.publicKey}\n${data}`;
  const bytes = new TextEncoder().encode(text);
  const signature = toBase64Url(new Uint8Array(await crypto.subtle.sign("Ed25519", signer.privateKey, bytes)));
  return { seq, action, subject, signer: signer.publicKey, data, signature };
}

async function recordsOf(community: TestCommunity): Promise<Wire[]> {
  const list = await bodyOf<{ records: Wire[] }>(await send("GET", community.path("/members"), { as: community.admin }));
  return list.records;
}

async function waitingPerson(community: TestCommunity): Promise<Person> {
  const person = await newPerson();
  const invite = await bodyOf<{ inviteCode: string }>(await send("POST", community.path("/invites"), { as: community.admin }));
  await send("POST", community.path("/join"), { body: { inviteCode: invite.inviteCode, memberKey: person.publicKey, profile: PROFILE } });
  return person;
}

async function firstRecord(community: TestCommunity): Promise<Wire> {
  const record = await signRecord(community, community.admin, { seq: 0, action: "make-admin", subject: community.admin.publicKey });
  expect((await send("POST", community.path("/records"), { as: community.admin, body: { record } })).status).toBe(201);
  return record;
}

test("the first record is taken from the only admin and is listed to every member", async () => {
  const community = await startCommunity();
  const member = await addMember(community);
  const record = await firstRecord(community);
  const list = await bodyOf<{ records: Wire[] }>(await send("GET", community.path("/members"), { as: member }));
  expect(list.records).toEqual([record]);
});

test("the first record is refused when one exists already, from a member, for another key or with the wrong number", async () => {
  const community = await startCommunity();
  const member = await addMember(community);
  const second = await signRecord(community, member, { seq: 0, action: "make-admin", subject: member.publicKey });
  expect((await send("POST", community.path("/records"), { as: member, body: { record: second } })).status).toBe(403);
  const other = await signRecord(community, community.admin, { seq: 0, action: "make-admin", subject: member.publicKey });
  expect((await send("POST", community.path("/records"), { as: community.admin, body: { record: other } })).status).toBe(400);
  const late = await signRecord(community, community.admin, { seq: 1, action: "make-admin", subject: community.admin.publicKey });
  expect((await send("POST", community.path("/records"), { as: community.admin, body: { record: late } })).status).toBe(400);
  await firstRecord(community);
  const again = await signRecord(community, community.admin, { seq: 0, action: "make-admin", subject: community.admin.publicKey });
  expect((await send("POST", community.path("/records"), { as: community.admin, body: { record: again } })).status).toBe(409);
});

test("an approval with a signed record is stored after the first record", async () => {
  const community = await startCommunity();
  await firstRecord(community);
  const person = await waitingPerson(community);
  const record = await signRecord(community, community.admin, { seq: 1, action: "approve", subject: person.publicKey });
  const response = await send("POST", community.path(`/members/${person.publicKey}/approve`), { as: community.admin, body: { record } });
  expect(response.status).toBe(200);
  expect((await recordsOf(community)).map((stored) => stored.action)).toEqual(["make-admin", "approve"]);
});

test("a record with a wrong signature, another signer, another subject or another action is refused and nothing changes", async () => {
  const community = await startCommunity();
  await firstRecord(community);
  const person = await waitingPerson(community);
  const stranger = await newPerson();
  const good = await signRecord(community, community.admin, { seq: 1, action: "approve", subject: person.publicKey });
  const forged = { ...good, signature: (await signRecord(community, stranger, { seq: 1, action: "approve", subject: person.publicKey })).signature };
  const bad = [
    forged,
    await signRecord(community, stranger, { seq: 1, action: "approve", subject: person.publicKey }),
    await signRecord(community, community.admin, { seq: 1, action: "approve", subject: stranger.publicKey }),
    await signRecord(community, community.admin, { seq: 1, action: "remove", subject: person.publicKey }),
  ];
  for (const record of bad) {
    const response = await send("POST", community.path(`/members/${person.publicKey}/approve`), { as: community.admin, body: { record } });
    expect(response.status).toBe(400);
  }
  expect(await recordsOf(community)).toHaveLength(1);
  const waiting = await bodyOf<{ waiting: unknown[] }>(await send("GET", community.path("/members"), { as: community.admin }));
  expect(waiting.waiting).toHaveLength(1);
});

test("a record that skips or repeats a number is refused", async () => {
  const community = await startCommunity();
  await firstRecord(community);
  const person = await waitingPerson(community);
  for (const seq of [0, 2]) {
    const record = await signRecord(community, community.admin, { seq, action: "approve", subject: person.publicKey });
    const response = await send("POST", community.path(`/members/${person.publicKey}/approve`), { as: community.admin, body: { record } });
    expect(response.status).toBe(409);
  }
});

test("role changes and removals are stored with their records", async () => {
  const community = await startCommunity();
  const member = await addMember(community);
  await firstRecord(community);
  const promote = await signRecord(community, community.admin, { seq: 1, action: "make-admin", subject: member.publicKey });
  expect((await send("POST", community.path(`/members/${member.publicKey}/role`), { as: community.admin, body: { role: "admin", record: promote } })).status).toBe(200);
  const demote = await signRecord(community, community.admin, { seq: 2, action: "remove-admin", subject: member.publicKey });
  expect((await send("POST", community.path(`/members/${member.publicKey}/role`), { as: community.admin, body: { role: "member", record: demote } })).status).toBe(200);
  const leave = await signRecord(community, member, { seq: 3, action: "remove", subject: member.publicKey });
  expect((await send("POST", community.path(`/members/${member.publicKey}/remove`), { as: member, body: { record: leave } })).status).toBe(200);
  expect((await recordsOf(community)).map((stored) => stored.action)).toEqual(["make-admin", "make-admin", "remove-admin", "remove"]);
});

test("a decision without a record still works and leaves no record", async () => {
  const community = await startCommunity();
  const person = await waitingPerson(community);
  const response = await send("POST", community.path(`/members/${person.publicKey}/approve`), { as: community.admin });
  expect(response.status).toBe(200);
  expect(await recordsOf(community)).toEqual([]);
});
