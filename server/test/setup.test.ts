import { expect, test } from "vitest";
import { ORIGIN, PROFILE, bodyOf, newPerson, send } from "./helpers";

// One Setup object serves the whole file, so these tests run in order.

async function pageCode(): Promise<{ html: string; code: string }> {
  const html = await (await send("GET", "/")).text();
  const code = /code=([\w-]{43})/.exec(html)?.[1] ?? "";
  return { html, code };
}

test("GET / shows the setup link and an inline QR code, with no external assets", async () => {
  const response = await send("GET", "/");
  expect(response.status).toBe(200);
  expect(response.headers.get("Content-Type")).toContain("text/html");
  const html = await response.text();
  expect(html).toContain(`href="chirkut://setup?server=${ORIGIN}&amp;code=`);
  expect(html).toContain("Open in Chirkut");
  expect(html).toContain("<svg");
  expect(html).not.toMatch(/(src|href)="https?:/);
});

test("the setup code is stored: a second visit shows the same code", async () => {
  expect((await pageCode()).code).toBe((await pageCode()).code);
  expect((await pageCode()).code).toHaveLength(43);
});

test("POST /setup refuses a wrong code and bad input without spending the code", async () => {
  const admin = await newPerson();
  const { code } = await pageCode();
  const valid = { code, name: "Village", adminKey: admin.publicKey, profile: PROFILE };

  const wrong = await send("POST", "/setup", { body: { ...valid, code: "x".repeat(43) } });
  expect(wrong.status).toBe(403);
  expect(await bodyOf(wrong)).toEqual({ error: expect.any(String) });

  expect((await send("POST", "/setup", { body: { ...valid, adminKey: "short" } })).status).toBe(400);
  expect((await send("POST", "/setup", { body: { ...valid, name: "" } })).status).toBe(400);
  expect((await send("POST", "/setup", { body: new TextEncoder().encode("not json") })).status).toBe(400);
  expect((await pageCode()).code).toBe(code);
});

test("POST /setup creates the community and its first admin, once", async () => {
  const admin = await newPerson();
  const { code } = await pageCode();
  const created = await send("POST", "/setup", { body: { code, name: "Village", adminKey: admin.publicKey, profile: PROFILE } });
  expect(created.status).toBe(201);
  const { community } = await bodyOf<{ community: string }>(created);

  const info = await send("GET", `/c/${community}`);
  expect(await bodyOf(info)).toEqual({ name: "Village", inviteRequired: true });
  const members = await bodyOf<{ members: { key: string; role: string }[] }>(await send("GET", `/c/${community}/members`, { as: admin }));
  expect(members.members).toEqual([{ key: admin.publicKey, role: "admin", profile: PROFILE }]);

  const again = await send("POST", "/setup", { body: { code, name: "Again", adminKey: admin.publicKey, profile: PROFILE } });
  expect(again.status).toBe(403);
});

test("after setup the page no longer shows a code", async () => {
  const { html, code } = await pageCode();
  expect(code).toBe("");
  expect(html).toContain("This server is set up");
});

test("unknown addresses and wrong methods fail with a JSON error", async () => {
  const wrongMethod = await send("GET", "/setup");
  expect(wrongMethod.status).toBe(405);
  expect(await bodyOf(wrongMethod)).toEqual({ error: expect.any(String) });
  expect((await send("GET", "/nothing")).status).toBe(404);
  expect((await send("GET", "/c/" + "a".repeat(22))).status).toBe(404);
  expect((await send("DELETE", "/c/" + "a".repeat(22) + "/members")).status).toBe(404);
});
