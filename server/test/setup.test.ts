import { expect, test } from "vitest";
import { PROFILE, bodyOf, newPerson, send } from "./helpers";

// One Setup object serves the whole file, so these tests run in order.

const SETUP_CODE_PATH = "/owner/setup-code";
const OWNER = { Authorization: "Bearer owner-code-for-tests" };

// Asks the owner route for a one-time setup code, as the app does.
async function ownerCode(): Promise<string> {
  const response = await send("POST", SETUP_CODE_PATH, { headers: OWNER });
  expect(response.status).toBe(200);
  return (await bodyOf<{ code: string }>(response)).code;
}

test("GET / of a fresh server is a ready page with no setup code, QR code or setup link", async () => {
  const response = await send("GET", "/");
  expect(response.status).toBe(200);
  expect(response.headers.get("Content-Type")).toContain("text/html");
  const html = await response.text();
  expect(html).toContain("This server is ready");
  expect(html).toContain('href="/owner"');
  expect(html).not.toContain("chirkut://setup");
  expect(html).not.toMatch(/code=/);
  expect(html).not.toContain("<svg");
  expect(html).not.toMatch(/(src|href)="https?:/);
});

test("the owner route refuses a missing or wrong owner code and gives no setup code", async () => {
  const other = { "CF-Connecting-IP": "198.51.100.20" };
  const missing = await send("POST", SETUP_CODE_PATH, { headers: other });
  expect(missing.status).toBe(403);
  const wrong = await send("POST", SETUP_CODE_PATH, { headers: { ...other, Authorization: "Bearer wrong" } });
  expect(wrong.status).toBe(403);
  expect(await bodyOf(wrong)).toEqual({ error: expect.any(String) });
  expect(wrong.headers.get("Set-Cookie")).toBeNull();
});

test("the owner route only answers POST, and too many wrong codes are rate limited", async () => {
  expect((await send("GET", SETUP_CODE_PATH, { headers: OWNER })).status).toBe(405);

  const address = { "CF-Connecting-IP": "198.51.100.21" };
  for (let attempt = 0; attempt < 5; attempt++) {
    await send("POST", SETUP_CODE_PATH, { headers: { ...address, Authorization: "Bearer wrong" } });
  }
  const limited = await send("POST", SETUP_CODE_PATH, { headers: { ...address, ...OWNER } });
  expect(limited.status).toBe(429);
});

test("the owner route gives a new working code each time", async () => {
  const first = await ownerCode();
  expect(first).toHaveLength(43);
  expect(await ownerCode()).not.toBe(first);
});

test("POST /setup refuses a wrong code and bad input without spending the code", async () => {
  const admin = await newPerson();
  const code = await ownerCode();
  const valid = { code, name: "Village", adminKey: admin.publicKey, profile: PROFILE };

  const wrong = await send("POST", "/setup", { body: { ...valid, code: "x".repeat(43) } });
  expect(wrong.status).toBe(403);
  expect(await bodyOf(wrong)).toEqual({ error: expect.any(String) });

  expect((await send("POST", "/setup", { body: { ...valid, adminKey: "short" } })).status).toBe(400);
  expect((await send("POST", "/setup", { body: { ...valid, name: "" } })).status).toBe(400);
  expect((await send("POST", "/setup", { body: new TextEncoder().encode("not json") })).status).toBe(400);
  expect((await send("POST", "/setup", { body: valid })).status).toBe(201);
});

test("POST /setup creates the community and its first admin, once", async () => {
  const admin = await newPerson();
  const code = await ownerCode();
  const created = await send("POST", "/setup", { body: { code, name: "Village", adminKey: admin.publicKey, profile: PROFILE } });
  expect(created.status).toBe(201);
  const { community } = await bodyOf<{ community: string }>(created);

  const info = await send("GET", `/c/${community}`);
  expect(await bodyOf(info)).toEqual({ name: "Village", inviteRequired: true, community });
  const members = await bodyOf<{ members: { key: string; role: string }[] }>(await send("GET", `/c/${community}/members`, { as: admin }));
  expect(members.members).toEqual([{ key: admin.publicKey, role: "admin", profile: PROFILE }]);

  const again = await send("POST", "/setup", { body: { code, name: "Again", adminKey: admin.publicKey, profile: PROFILE } });
  expect(again.status).toBe(403);
});

test("once a community exists the page says the server is set up, still with no code", async () => {
  const html = await (await send("GET", "/")).text();
  expect(html).toContain("This server is set up");
  expect(html).not.toMatch(/code=/);
});

test("the owner route still works after the first community", async () => {
  expect(await ownerCode()).toHaveLength(43);
});

test("unknown addresses and wrong methods fail with a JSON error", async () => {
  const wrongMethod = await send("GET", "/setup");
  expect(wrongMethod.status).toBe(405);
  expect(await bodyOf(wrongMethod)).toEqual({ error: expect.any(String) });
  expect((await send("GET", "/nothing")).status).toBe(404);
  expect((await send("GET", "/c/" + "a".repeat(22))).status).toBe(404);
  expect((await send("DELETE", "/c/" + "a".repeat(22) + "/members")).status).toBe(404);
});
