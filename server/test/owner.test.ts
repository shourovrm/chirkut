import { SELF, env } from "cloudflare:test";
import { expect, test } from "vitest";
import worker from "../src/index";
import { ORIGIN, PROFILE, bodyOf, newPerson, send } from "./helpers";

// One Setup object serves the whole file, so these tests run in order.

const OWNER_CODE = "owner-code-for-tests";
const OLD_KEY = "k".repeat(43);

function post(path: string, fields: Record<string, string>, options: { cookie?: string; address?: string } = {}) {
  const headers = new Headers({ "Content-Type": "application/x-www-form-urlencoded" });
  if (options.cookie) {
    headers.set("Cookie", options.cookie);
  }
  headers.set("CF-Connecting-IP", options.address ?? "203.0.113.1");
  return SELF.fetch(ORIGIN + path, { method: "POST", headers, body: new URLSearchParams(fields).toString(), redirect: "manual" });
}

async function signIn(address = "203.0.113.1"): Promise<string> {
  const response = await post("/owner/sign-in", { code: OWNER_CODE }, { address });
  expect(response.status).toBe(303);
  return /(__Host-owner=[^;]+)/.exec(response.headers.get("Set-Cookie") ?? "")?.[1] ?? "";
}

async function dashboard(cookie: string): Promise<string> {
  return (await SELF.fetch(ORIGIN + "/owner", { headers: { Cookie: cookie } })).text();
}

// Makes a community through an owner setup link, as the app would.
async function createCommunity(cookie: string, name: string): Promise<{ id: string; admin: Awaited<ReturnType<typeof newPerson>> }> {
  const link = await (await post("/owner/new-community", {}, { cookie })).text();
  const code = /code=([\w-]{43})/.exec(link)?.[1] ?? "";
  const admin = await newPerson();
  const created = await send("POST", "/setup", { body: { code, name, adminKey: admin.publicKey, profile: PROFILE } });
  expect(created.status).toBe(201);
  return { id: (await bodyOf<{ community: string }>(created)).community, admin };
}

test("a wrong owner code is refused, and too many wrong codes are rate limited", async () => {
  const wrong = await post("/owner/sign-in", { code: "wrong" }, { address: "198.51.100.7" });
  expect(wrong.status).toBe(403);
  expect(wrong.headers.get("Set-Cookie")).toBeNull();

  for (let attempt = 0; attempt < 4; attempt++) {
    await post("/owner/sign-in", { code: "wrong" }, { address: "198.51.100.7" });
  }
  const limited = await post("/owner/sign-in", { code: OWNER_CODE }, { address: "198.51.100.7" });
  expect(limited.status).toBe(429);
  expect(limited.headers.get("Set-Cookie")).toBeNull();
});

test("the right code gives a session cookie that scripts cannot read and other sites cannot send", async () => {
  const response = await post("/owner/sign-in", { code: OWNER_CODE });
  const cookie = response.headers.get("Set-Cookie") ?? "";
  expect(cookie).toContain("HttpOnly");
  expect(cookie).toContain("Secure");
  expect(cookie).toContain("SameSite=Strict");
});

test("every action is refused without a session, and the page asks for the code", async () => {
  expect(await (await SELF.fetch(ORIGIN + "/owner")).text()).toContain("Owner sign-in");
  for (const path of ["new-community", "recover", "reset", "sign-out"]) {
    expect((await post(`/owner/${path}`, { community: "a".repeat(22) })).status).toBe(401);
  }
  expect((await post("/owner/new-community", {}, { cookie: "__Host-owner=1.forged" })).status).toBe(401);
  expect((await post("/owner/new-community", {}, { cookie: `__Host-owner=${Date.now() + 1e6}.${"A".repeat(43)}` })).status).toBe(401);
});

test("the owner's setup link makes a community once and closes the ready page", async () => {
  expect(await (await send("GET", "/")).text()).toContain("This server is ready");
  const cookie = await signIn();

  const link = await (await post("/owner/new-community", {}, { cookie })).text();
  const code = /code=([\w-]{43})/.exec(link)?.[1] ?? "";
  expect(link).toContain("<svg");
  const admin = await newPerson();
  const body = { code, name: "Village", adminKey: admin.publicKey, profile: PROFILE };
  expect((await send("POST", "/setup", { body })).status).toBe(201);
  expect((await send("POST", "/setup", { body })).status).toBe(403);

  const home = await (await send("GET", "/")).text();
  expect(home).toContain("This server is set up");
  expect(home).toContain('href="/owner"');
});

test("the list shows each community with its members, admins and people waiting", async () => {
  const cookie = await signIn();
  const second = await createCommunity(cookie, "Lane 5");
  const invite = await bodyOf<{ inviteCode: string }>(await send("POST", `/c/${second.id}/invites`, { as: second.admin }));
  await send("POST", `/c/${second.id}/join`, { body: { inviteCode: invite.inviteCode, memberKey: (await newPerson()).publicKey, profile: PROFILE } });

  const html = await dashboard(cookie);
  expect(html).toContain("Village");
  expect(html).toContain("Lane 5");
  expect(html).toContain("1 members, 1 admins, 1 waiting");
  expect(html).toContain(new Date().toISOString().slice(0, 10));
});

test("a recovery link makes an approved admin once and keeps the members", async () => {
  const cookie = await signIn();
  const { id, admin } = await createCommunity(cookie, "Recovered");
  const invite = await bodyOf<{ inviteCode: string }>(await send("POST", `/c/${id}/invites`, { as: admin }));
  const member = await newPerson();
  await send("POST", `/c/${id}/join`, { body: { inviteCode: invite.inviteCode, memberKey: member.publicKey, profile: PROFILE } });
  await send("POST", `/c/${id}/members/${member.publicKey}/approve`, { as: admin });

  // The pasted link is split in the browser: only the community goes to the server.
  const dashboardHtml = await dashboard(cookie);
  expect(dashboardHtml).not.toMatch(/name="key"/);
  expect(dashboardHtml).toContain("location.hash".length ? "#key=" : "");
  expect((await post("/owner/recover", { community: id, key: OLD_KEY }, { cookie })).status).toBe(400);
  expect((await post("/owner/recover", { community: "b".repeat(22) }, { cookie })).status).toBe(404);

  const response = await post("/owner/recover", { community: id }, { cookie });
  const page = await response.text();
  const code = /data-code="([\w-]+)"/.exec(page)?.[1] ?? "";
  expect(code).not.toBe("");
  expect(page).not.toContain(OLD_KEY);
  expect(page).toContain("location.hash");


  const rescuer = await newPerson();
  const joined = await send("POST", `/c/${id}/join`, { body: { inviteCode: code, memberKey: rescuer.publicKey, profile: PROFILE } });
  expect(joined.status).toBe(201);
  const listed = await bodyOf<{ members: { key: string; role: string }[] }>(await send("GET", `/c/${id}/members`, { as: rescuer }));
  expect(listed.members.map((entry) => entry.role)).toEqual(["admin", "member", "admin"]);
  expect(listed.members.map((entry) => entry.key)).toContain(member.publicKey);

  const again = await send("POST", `/c/${id}/join`, { body: { inviteCode: code, memberKey: (await newPerson()).publicKey, profile: PROFILE } });
  expect(again.status).toBe(403);
});

test("a reset needs the typed name, then deletes everything the community held", async () => {
  const cookie = await signIn();
  const { id, admin } = await createCommunity(cookie, "To reset");
  const upload = await send("POST", `/c/${id}/files`, { as: admin, body: new Uint8Array(10) });
  expect(upload.status).toBe(201);

  expect((await post("/owner/reset", { community: id, name: "to reset" }, { cookie })).status).toBe(400);
  expect((await send("GET", `/c/${id}/members`, { as: admin })).status).toBe(200);

  expect((await post("/owner/reset", { community: id, name: "To reset" }, { cookie })).status).toBe(303);
  expect((await send("GET", `/c/${id}/members`, { as: admin })).status).toBe(410);
  expect(await dashboard(cookie)).not.toContain("To reset");
  expect(await env.COMMUNITY.getByName(id).summary()).toEqual({ members: 0, admins: 0, waiting: 0 });
});

test("a new name shows in the member list, to an invited person and on the owner's page", async () => {
  const cookie = await signIn();
  const { id, admin } = await createCommunity(cookie, "Old name");

  expect((await send("PUT", `/c/${id}/name`, { as: admin, body: { name: "New name" } })).status).toBe(200);

  expect(await bodyOf(await send("GET", `/c/${id}/members`, { as: admin }))).toMatchObject({ name: "New name" });
  expect(await bodyOf(await send("GET", `/c/${id}`))).toMatchObject({ name: "New name" });
  const page = await dashboard(cookie);
  expect(page).toContain("New name");
  expect(page).not.toContain("Old name");
});

test("deleting a community others are in shows the date with a Keep button", async () => {
  const cookie = await signIn();
  const { id, admin } = await createCommunity(cookie, "To plan");
  const invite = await bodyOf<{ inviteCode: string }>(await send("POST", `/c/${id}/invites`, { as: admin }));
  const member = await newPerson();
  await send("POST", `/c/${id}/join`, { body: { inviteCode: invite.inviteCode, memberKey: member.publicKey, profile: PROFILE } });
  await send("POST", `/c/${id}/members/${member.publicKey}/approve`, { as: admin });

  expect((await post("/owner/reset", { community: id, name: "To plan" }, { cookie })).status).toBe(303);
  expect(await dashboard(cookie)).toContain("Keep community");
  expect((await post("/owner/keep", { community: id }, { cookie })).status).toBe(303);
  expect(await dashboard(cookie)).not.toContain("Keep community");
});

test("signing out clears the cookie", async () => {
  const cookie = await signIn();
  const response = await post("/owner/sign-out", {}, { cookie });
  expect(response.headers.get("Set-Cookie")).toContain("Max-Age=0");
});

test("without an owner code the pages only say how to set it", async () => {
  const bare = { ...env, OWNER_CODE: undefined } as unknown as Env;
  const page = await worker.fetch(new Request(ORIGIN + "/owner"), bare);
  expect(await page.text()).toContain("wrangler secret put OWNER_CODE");
  const attempt = await worker.fetch(new Request(ORIGIN + "/owner/sign-in", { method: "POST", body: "code=x" }), bare);
  expect(attempt.headers.get("Set-Cookie")).toBeNull();
});
