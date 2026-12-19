import { env, runDurableObjectAlarm, runInDurableObject } from "cloudflare:test";
import { beforeEach, expect, test } from "vitest";
import { sha256, toBase64Url, fromBase64Url } from "../src/lib/bytes";
import { type Person, type TestCommunity, addMember, bodyOf, newPerson, send, startCommunity } from "./helpers";

const DAY = 24 * 60 * 60 * 1000;
const SEALED = toBase64Url(new TextEncoder().encode("sealed"));

let community: TestCommunity;
let member: Person;
beforeEach(async () => {
  community = await startCommunity();
  member = await addMember(community);
});

function inside<T>(work: (sql: SqlStorage) => T | Promise<T>): Promise<T> {
  return runInDurableObject(env.COMMUNITY.getByName(community.id), (_instance, state) => work(state.storage.sql));
}

async function newPass(owner: Person = member, days = 7): Promise<{ pass: string; expiresAt: number }> {
  const response = await send("POST", community.path("/guests"), { as: owner, body: { days } });
  expect(response.status).toBe(201);
  return bodyOf(response);
}

async function tokenHashOf(guest: Person): Promise<string> {
  return toBase64Url(await sha256(fromBase64Url(guest.deliveryToken)));
}

async function redeem(pass: string, guest: Person) {
  return send("POST", community.path("/guests/redeem"), {
    body: { pass, publicKey: guest.publicKey, deliveryTokenHash: await tokenHashOf(guest) },
  });
}

async function newGuest(owner: Person = member): Promise<Person> {
  const guest = await newPerson();
  const { pass } = await newPass(owner);
  expect((await redeem(pass, guest)).status).toBe(200);
  return guest;
}

function leaveForGuest(guest: Person, token = guest.deliveryToken) {
  return send("POST", community.path(`/mailboxes/${guest.publicKey}`), {
    headers: { "Delivery-Token": token },
    body: { message: SEALED },
  });
}

async function mailboxOf(person: Person, path: string): Promise<{ id: number; message: string }[]> {
  const response = await send("GET", community.path(path), { as: person });
  expect(response.status).toBe(200);
  return (await bodyOf<{ messages: { id: number; message: string }[] }>(response)).messages;
}

test("a member asks for a pass for one day, a week or a month, and nobody else does", async () => {
  for (const days of [1, 7, 30]) {
    const pass = await newPass(member, days);
    expect(pass.expiresAt).toBeGreaterThan(Date.now() + (days - 1) * DAY);
    expect(pass.expiresAt).toBeLessThanOrEqual(Date.now() + days * DAY);
  }
  expect((await send("POST", community.path("/guests"), { as: member, body: { days: 3 } })).status).toBe(400);
  expect((await send("POST", community.path("/guests"), { as: await newPerson(), body: { days: 1 } })).status).toBe(403);
  expect((await send("POST", community.path("/guests"), { body: { days: 1 } })).status).toBe(401);
});

test("a pass is redeemed once by one key, and only the right code works", async () => {
  const { pass } = await newPass();
  const guest = await newPerson();
  expect((await redeem("A".repeat(43), guest)).status).toBe(404);
  const answer = await redeem(pass, guest);
  expect(answer.status).toBe(200);
  expect((await bodyOf<{ memberKey: string }>(answer)).memberKey).toBe(member.publicKey);
  // The same phone may repeat it; another key may not take the pass over.
  expect((await redeem(pass, guest)).status).toBe(200);
  expect((await redeem(pass, await newPerson())).status).toBe(409);
});

test("a guest leaves messages only with its member", async () => {
  const guest = await newGuest();
  const other = await addMember(community);
  expect((await send("POST", community.path("/guest/messages"), { as: guest, body: { message: SEALED } })).status).toBe(201);
  expect(await mailboxOf(member, "/mailbox")).toHaveLength(1);
  expect(await mailboxOf(other, "/mailbox")).toHaveLength(0);

  // Nothing in the guest's request names a recipient, and the open route needs a token it does not hold.
  const toOther = await send("POST", community.path(`/mailboxes/${other.publicKey}`), { as: guest, body: { message: SEALED } });
  expect(toOther.status).toBe(403);
  expect((await send("POST", community.path("/guest/messages"), { body: { message: SEALED } })).status).toBe(401);
});

test("a guest takes only its member's key packages and uses no member route", async () => {
  const guest = await newGuest();
  const other = await addMember(community);
  await send("POST", community.path("/key-packages"), { as: member, body: { keyPackages: ["bWluZQ"] } });
  await send("POST", community.path("/key-packages"), { as: other, body: { keyPackages: ["b3RoZXI"] } });

  const taken = await send("POST", community.path("/guest/key-package"), { as: guest });
  expect(await bodyOf(taken)).toEqual({ keyPackage: "bWluZQ" });
  expect((await send("POST", community.path("/guest/key-package"), { as: guest })).status).toBe(404);
  const ofOther = await send("POST", community.path(`/members/${other.publicKey}/key-package`), { as: guest });
  expect(ofOther.status).toBe(403);
  expect((await send("GET", community.path("/members"), { as: guest })).status).toBe(403);
  expect((await send("GET", community.path("/mailbox"), { as: guest })).status).toBe(403);
  expect((await send("POST", community.path("/key-packages"), { as: guest, body: { keyPackages: ["QQ"] } })).status).toBe(403);
});

test("a guest reads and clears only its own mailbox", async () => {
  const guest = await newGuest();
  const other = await newGuest();
  expect((await leaveForGuest(guest)).status).toBe(201);
  expect((await leaveForGuest(guest, other.deliveryToken)).status).toBe(403);

  expect(await mailboxOf(other, "/guest/mailbox")).toHaveLength(0);
  const own = await mailboxOf(guest, "/guest/mailbox");
  expect(own.map((entry) => entry.message)).toEqual([SEALED]);

  const foreign = await send("POST", community.path("/guest/mailbox/ack"), { as: other, body: { ids: [own[0].id] } });
  expect(await bodyOf(foreign)).toEqual({ deleted: 0 });
  const cleared = await send("POST", community.path("/guest/mailbox/ack"), { as: guest, body: { ids: [own[0].id] } });
  expect(await bodyOf(cleared)).toEqual({ deleted: 1 });
});

test("a pass that ran out stops working without anyone ending it", async () => {
  const guest = await newGuest();
  await leaveForGuest(guest);
  await inside((sql) => sql.exec("UPDATE guests SET expires_at = ?", Date.now() - 1));

  expect((await send("GET", community.path("/guest/mailbox"), { as: guest })).status).toBe(403);
  expect((await send("POST", community.path("/guest/messages"), { as: guest, body: { message: SEALED } })).status).toBe(403);
  expect((await send("POST", community.path("/guest/key-package"), { as: guest })).status).toBe(403);
  expect((await leaveForGuest(guest)).status).toBe(403);
  const { pass } = await newPass();
  await inside((sql) => sql.exec("UPDATE guests SET expires_at = ?", Date.now() - 1));
  expect((await redeem(pass, await newPerson())).status).toBe(404);
});

test("the clean-up alarm removes ended passes and their mailboxes", async () => {
  const guest = await newGuest();
  await leaveForGuest(guest);
  await newPass();
  await inside((sql) => sql.exec("UPDATE guests SET expires_at = ?", Date.now() - 1));
  expect(await runDurableObjectAlarm(env.COMMUNITY.getByName(community.id))).toBe(true);
  const left = await inside((sql) => ({
    passes: sql.exec("SELECT count(*) AS total FROM guests").one().total,
    messages: sql.exec("SELECT count(*) AS total FROM messages WHERE recipient = ?", guest.publicKey).one().total,
  }));
  expect(left).toEqual({ passes: 0, messages: 0 });
});

test("a member lists the passes it made and ends a guest's, and nobody else can", async () => {
  const guest = await newGuest();
  await leaveForGuest(guest);
  await newPass();
  const listed = await bodyOf<{ guests: { guestKey: string | null; expiresAt: number }[] }>(
    await send("GET", community.path("/guests"), { as: member }),
  );
  const keys = listed.guests.map((entry) => entry.guestKey);
  expect(keys).toHaveLength(2);
  expect(keys).toContain(guest.publicKey);
  expect(keys).toContain(null);
  expect((await bodyOf<{ guests: unknown[] }>(await send("GET", community.path("/guests"), { as: await addMember(community) }))).guests).toEqual([]);

  const end = community.path(`/guests/${guest.publicKey}/end`);
  expect((await send("POST", end, { as: await addMember(community) })).status).toBe(404);
  expect((await send("POST", end, { as: guest })).status).toBe(403);
  expect((await send("POST", end, { as: member })).status).toBe(200);

  expect((await send("GET", community.path("/guest/mailbox"), { as: guest })).status).toBe(403);
  expect((await leaveForGuest(guest)).status).toBe(403);
  expect((await send("POST", end, { as: member })).status).toBe(404);
  const messages = await inside((sql) => sql.exec("SELECT count(*) AS total FROM messages WHERE recipient = ?", guest.publicKey).one().total);
  expect(messages).toBe(0);
});

test("removing the member ends the passes it made", async () => {
  const guest = await newGuest();
  await send("POST", community.path(`/members/${member.publicKey}/remove`), { as: community.admin });
  expect((await send("GET", community.path("/guest/mailbox"), { as: guest })).status).toBe(403);
});
