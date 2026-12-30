import { beforeEach, expect, test, vi } from "vitest";
import { PROFILE, type TestCommunity, addMember, bodyOf, newPerson, send, startCommunity } from "./helpers";

interface MemberList {
  members: { key: string; role: string; profile: string }[];
  waiting?: { key: string; profile: string }[];
}

let community: TestCommunity;
beforeEach(async () => {
  community = await startCommunity();
});

async function openInvite(): Promise<string> {
  const response = await send("POST", community.path("/invites"), { as: community.admin });
  expect(response.status).toBe(201);
  return (await bodyOf<{ inviteCode: string }>(response)).inviteCode;
}

async function askToJoin(inviteCode: string, memberKey: string): Promise<Response> {
  return send("POST", community.path("/join"), { body: { inviteCode, memberKey, profile: PROFILE } });
}

test("GET /c/{c} tells the name and that an invite is needed, to anyone", async () => {
  expect(await bodyOf(await send("GET", community.path("")))).toEqual({ name: "Test community", inviteRequired: true, community: community.id });
});

test("a browser gets a page that opens the invite or the contact code in the app", async () => {
  const response = await send("GET", community.path(""), { headers: { "Sec-Fetch-Mode": "navigate" } });
  expect(response.headers.get("Content-Type")).toContain("text/html");
  const html = await response.text();
  expect(html).toContain("Join Test community");
  expect(html).toContain("chirkut://join?link=");
  expect(html).toContain("chirkut://contact?link=");
  expect(html).toContain("/releases/latest/download/chirkut-arm64-v8a.apk");
  expect(html).toContain("/releases/latest/download/chirkut-armeabi-v7a.apk");
  const nonce = /<script nonce="([\w-]+)">/.exec(html)?.[1];
  expect(response.headers.get("Content-Security-Policy")).toContain(`script-src 'nonce-${nonce}'`);
});

test("a group invite lets 50 people ask to join, and no more", async () => {
  const made = await send("POST", community.path("/invites"), { as: community.admin, body: { expiresInSeconds: 3600, uses: 50 } });
  const { inviteCode } = await bodyOf<{ inviteCode: string }>(made);
  for (let joined = 0; joined < 50; joined++) {
    expect((await askToJoin(inviteCode, (await newPerson()).publicKey)).status).toBe(202);
  }
  expect((await askToJoin(inviteCode, (await newPerson()).publicKey)).status).toBe(403);
});

test("two people cannot both take the last use of an invite", async () => {
  const code = await openInvite();
  const people = await Promise.all([newPerson(), newPerson()]);
  const answers = await Promise.all(people.map((person) => askToJoin(code, person.publicKey)));
  expect(answers.filter((answer) => answer.status === 202)).toHaveLength(1);
  expect(answers.filter((answer) => answer.status === 403)).toHaveLength(1);
});

test.each([0, 2, 51, "50", null])("an invite for %s people is refused", async (uses) => {
  const response = await send("POST", community.path("/invites"), { as: community.admin, body: { expiresInSeconds: 3600, uses } });
  expect(response.status).toBe(400);
});

test("only an admin makes an invite", async () => {
  const member = await addMember(community);
  expect((await send("POST", community.path("/invites"), { as: member })).status).toBe(403);
});

test("a new invite replaces the old one", async () => {
  const first = await openInvite();
  const second = await openInvite();
  const person = await newPerson();
  expect((await askToJoin(first, person.publicKey)).status).toBe(403);
  expect((await askToJoin(second, person.publicKey)).status).toBe(202);
});

async function openInviteFor(expiresInSeconds: unknown): Promise<Response> {
  return send("POST", community.path("/invites"), { as: community.admin, body: { expiresInSeconds } });
}

test.each([
  ["an hour", 3600],
  ["a day", 86_400],
  ["a week", 604_800],
])("an invite for %s is refused once that time has passed", async (_name, seconds) => {
  vi.useFakeTimers({ toFake: ["Date"] });
  try {
    const { inviteCode, expiresAt } = await bodyOf<{ inviteCode: string; expiresAt: number }>(await openInviteFor(seconds));
    expect(expiresAt).toBe(Date.now() + seconds * 1000);
    const person = await newPerson();
    vi.setSystemTime(expiresAt);
    expect((await askToJoin(inviteCode, person.publicKey)).status).toBe(403);
    vi.setSystemTime(expiresAt - 1);
    expect((await askToJoin(inviteCode, person.publicKey)).status).toBe(202);
  } finally {
    vi.useRealTimers();
  }
});

test("an app that names no time gets an invite for a day", async () => {
  const response = await send("POST", community.path("/invites"), { as: community.admin });
  const { expiresAt } = await bodyOf<{ expiresAt: number }>(response);
  expect(Math.abs(expiresAt - Date.now() - 86_400_000)).toBeLessThan(5000);
});

test.each([0, -1, 60, 604_801, "3600", null])("an invite for %s seconds is refused", async (seconds) => {
  expect((await openInviteFor(seconds)).status).toBe(400);
});

test("joining with a wrong code or with no invite open is refused", async () => {
  const person = await newPerson();
  expect((await askToJoin("nope", person.publicKey)).status).toBe(403);
  await openInvite();
  expect((await askToJoin("nope", person.publicKey)).status).toBe(403);
});

test("an invite works once, and the person then waits for approval", async () => {
  const code = await openInvite();
  const person = await newPerson();
  expect((await askToJoin(code, person.publicKey)).status).toBe(202);
  expect((await askToJoin(code, (await newPerson()).publicKey)).status).toBe(403);

  const asAdmin = await bodyOf<MemberList>(await send("GET", community.path("/members"), { as: community.admin }));
  expect(asAdmin.waiting).toEqual([{ key: person.publicKey, profile: PROFILE }]);
  expect(asAdmin.members.map((member) => member.key)).toEqual([community.admin.publicKey]);
  // Waiting people cannot act as members yet.
  expect((await send("GET", community.path("/members"), { as: person })).status).toBe(403);
});

// The app asks this way whether the link it made earlier can still be shared.
test("a member who joins again learns whether the invite is open, and uses none of it", async () => {
  const code = await openInvite();
  expect((await askToJoin(code, community.admin.publicKey)).status).toBe(409);
  expect((await askToJoin(code, (await newPerson()).publicKey)).status).toBe(202);
  expect((await askToJoin(code, community.admin.publicKey)).status).toBe(403);
});

test("a key that is already in the community cannot join again", async () => {
  const code = await openInvite();
  expect((await askToJoin(code, community.admin.publicKey)).status).toBe(409);
});

test("join validates its input", async () => {
  const code = await openInvite();
  expect((await askToJoin(code, "short")).status).toBe(400);
  const noProfile = await send("POST", community.path("/join"), { body: { inviteCode: code, memberKey: (await newPerson()).publicKey } });
  expect(noProfile.status).toBe(400);
});

test("an admin approves a waiting person; others cannot", async () => {
  const person = await newPerson();
  await askToJoin(await openInvite(), person.publicKey);
  const member = await addMember(community);
  expect((await send("POST", community.path(`/members/${person.publicKey}/approve`), { as: member })).status).toBe(403);
  expect((await send("POST", community.path(`/members/${person.publicKey}/approve`), { as: community.admin })).status).toBe(200);
  expect((await send("GET", community.path("/members"), { as: person })).status).toBe(200);
  const again = await send("POST", community.path(`/members/${person.publicKey}/approve`), { as: community.admin });
  expect(again.status).toBe(404);
});

test("members see members with roles and profiles; only admins see who is waiting", async () => {
  const member = await addMember(community);
  await askToJoin(await openInvite(), (await newPerson()).publicKey);
  const asMember = await bodyOf<MemberList>(await send("GET", community.path("/members"), { as: member }));
  expect(asMember.waiting).toBeUndefined();
  expect(asMember.members).toEqual([
    { key: community.admin.publicKey, role: "admin", profile: PROFILE },
    { key: member.publicKey, role: "member", profile: PROFILE },
  ]);
});

test("an admin removes a member, who is then locked out", async () => {
  const member = await addMember(community);
  const removed = await send("POST", community.path(`/members/${member.publicKey}/remove`), { as: community.admin });
  expect(removed.status).toBe(200);
  expect((await send("GET", community.path("/members"), { as: member })).status).toBe(403);
});

test("a member can remove themselves but not someone else", async () => {
  const first = await addMember(community);
  const second = await addMember(community);
  expect((await send("POST", community.path(`/members/${second.publicKey}/remove`), { as: first })).status).toBe(403);
  expect((await send("POST", community.path(`/members/${first.publicKey}/remove`), { as: first })).status).toBe(200);
});

test("removing someone who is not there is a 404", async () => {
  const stranger = await newPerson();
  expect((await send("POST", community.path(`/members/${stranger.publicKey}/remove`), { as: community.admin })).status).toBe(404);
});

test("the last admin cannot be removed or leave", async () => {
  const byAdmin = await send("POST", community.path(`/members/${community.admin.publicKey}/remove`), { as: community.admin });
  expect(byAdmin.status).toBe(409);
  expect(await bodyOf(byAdmin)).toEqual({ error: "a community must keep at least one admin" });
});

test("an admin hands the role on, then the first admin may leave", async () => {
  const member = await addMember(community);
  const promoted = await send("POST", community.path(`/members/${member.publicKey}/role`), { as: community.admin, body: { role: "admin" } });
  expect(promoted.status).toBe(200);
  expect((await send("POST", community.path(`/members/${community.admin.publicKey}/remove`), { as: community.admin })).status).toBe(200);
  // The remaining admin is now the last one.
  const demote = await send("POST", community.path(`/members/${member.publicKey}/role`), { as: member, body: { role: "member" } });
  expect(demote.status).toBe(409);
});

test("the last admin cannot be made an ordinary member", async () => {
  const response = await send("POST", community.path(`/members/${community.admin.publicKey}/role`), { as: community.admin, body: { role: "member" } });
  expect(response.status).toBe(409);
});

test("role changes are for admins and need a valid role and a real member", async () => {
  const member = await addMember(community);
  const other = await addMember(community);
  const asMember = await send("POST", community.path(`/members/${other.publicKey}/role`), { as: member, body: { role: "admin" } });
  expect(asMember.status).toBe(403);
  const invalid = await send("POST", community.path(`/members/${member.publicKey}/role`), { as: community.admin, body: { role: "owner" } });
  expect(invalid.status).toBe(400);
  const stranger = await newPerson();
  const unknown = await send("POST", community.path(`/members/${stranger.publicKey}/role`), { as: community.admin, body: { role: "admin" } });
  expect(unknown.status).toBe(404);
});

test("a member updates their profile, delivery token hash and push address", async () => {
  const member = await addMember(community);
  const update = await send("PUT", community.path("/me"), {
    as: member,
    body: { profile: "bmV3", deliveryTokenHash: "A".repeat(43), pushAddress: "push-1" },
  });
  expect(update.status).toBe(200);
  const list = await bodyOf<MemberList>(await send("GET", community.path("/members"), { as: member }));
  expect(list.members.find((entry) => entry.key === member.publicKey)?.profile).toBe("bmV3");
});

test("PUT /me refuses an empty update and bad values, and changes nothing", async () => {
  const member = await addMember(community);
  expect((await send("PUT", community.path("/me"), { as: member, body: {} })).status).toBe(400);
  const bad = await send("PUT", community.path("/me"), { as: member, body: { profile: "bmV3", deliveryTokenHash: "short" } });
  expect(bad.status).toBe(400);
  const list = await bodyOf<MemberList>(await send("GET", community.path("/members"), { as: member }));
  expect(list.members.find((entry) => entry.key === member.publicKey)?.profile).toBe(PROFILE);
  expect((await send("PUT", community.path("/me"), { as: member, body: { profile: "not base64url!" } })).status).toBe(400);
});
