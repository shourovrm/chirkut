import { env, runInDurableObject } from "cloudflare:test";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { READ_TOKEN, call, postJson } from "./helpers";

const GOOD_REPORT = {
  duration: 93,
  connectionKind: "relay",
  packetsLost: 4,
  jitter: 12.5,
  roundTripTime: 80,
  reconnects: 1,
  endReason: "hangup",
  rating: 4,
  problems: "echo",
  phoneModel: "Pixel 8",
  androidVersion: "15",
  networkType: "wifi",
  appVersion: "0.1.0",
};
const readEnv = { REPORTS_READ_TOKEN: READ_TOKEN };
const readHeaders = { Authorization: `Bearer ${READ_TOKEN}` };

beforeEach(async () => {
  vi.useFakeTimers({ toFake: ["Date"] });
  // Durable Object storage outlives a test; start each one with no reports.
  await runInDurableObject(env.REPORT_STORE.getByName("reports"), (_store, state) => {
    state.storage.sql.exec("DELETE FROM reports");
  });
});
afterEach(() => {
  vi.useRealTimers();
});

describe("POST /reports", () => {
  it("stores an allowed report with its arrival time", async () => {
    vi.setSystemTime(new Date("2026-11-20T10:00:00Z"));
    const response = await postJson("/reports", GOOD_REPORT);
    expect(response.status).toBe(201);

    const list = await call("/reports", { headers: readHeaders }, readEnv);
    expect(await list.json()).toEqual([{ receivedAt: Date.parse("2026-11-20T10:00:00Z"), report: GOOD_REPORT }]);
  });

  it("accepts a report with only some of the keys", async () => {
    expect((await postJson("/reports", { rating: 5 })).status).toBe(201);
  });

  it.each(["userId", "deviceId", "ip", "name", "email"])("rejects the key %s", async (key) => {
    const response = await postJson("/reports", { ...GOOD_REPORT, [key]: "x" });
    expect(response.status).toBe(400);
    expect(await response.json()).toEqual({ error: expect.stringContaining(key) });
  });

});

describe("POST /reports rejections", () => {
  it("stores nothing when a report is rejected", async () => {
    await postJson("/reports", { ...GOOD_REPORT, userId: "x" });
    const list = await call("/reports", { headers: readHeaders }, readEnv);
    expect(await list.json()).toEqual([]);
  });

  it.each([
    ["an empty object", {}],
    ["a nested object", { rating: { a: 1 } }],
    ["a list", { problems: ["echo"] }],
    ["null", { rating: null }],
    ["a long text", { problems: "x".repeat(201) }],
  ])("rejects %s", async (_name, body) => {
    expect((await postJson("/reports", body)).status).toBe(400);
  });

  it("rejects a body that is not a JSON object", async () => {
    expect((await call("/reports", { method: "POST", body: "oops" })).status).toBe(400);
    expect((await call("/reports", { method: "POST", body: "[1]" })).status).toBe(400);
  });

  it("rejects a body over 8 KB with 413", async () => {
    const response = await call("/reports", { method: "POST", body: JSON.stringify({ problems: "x".repeat(9000) }) });
    expect(response.status).toBe(413);
  });

  it("answers 405 to other methods", async () => {
    expect((await call("/reports", { method: "DELETE" })).status).toBe(405);
  });
});

describe("GET /reports", () => {
  it("answers 401 without a token", async () => {
    expect((await call("/reports", {}, readEnv)).status).toBe(401);
  });

  it("answers 401 with the wrong token", async () => {
    const response = await call("/reports", { headers: { Authorization: "Bearer wrong" } }, readEnv);
    expect(response.status).toBe(401);
  });

  it("answers 401 to a different authorization scheme", async () => {
    const response = await call("/reports", { headers: { Authorization: READ_TOKEN } }, readEnv);
    expect(response.status).toBe(401);
  });

  it("answers 503 when REPORTS_READ_TOKEN is not set", async () => {
    const response = await call("/reports", { headers: readHeaders }, { REPORTS_READ_TOKEN: undefined });
    expect(response.status).toBe(503);
  });

  it("lists reports oldest first", async () => {
    vi.setSystemTime(1000);
    await postJson("/reports", { rating: 1 });
    vi.setSystemTime(2000);
    await postJson("/reports", { rating: 2 });
    const list = await call("/reports", { headers: readHeaders }, readEnv);
    expect(await list.json()).toEqual([
      { receivedAt: 1000, report: { rating: 1 } },
      { receivedAt: 2000, report: { rating: 2 } },
    ]);
  });

  it("forgets reports older than 30 days", async () => {
    vi.setSystemTime(Date.parse("2026-01-01T00:00:00Z"));
    await postJson("/reports", { rating: 1 });
    vi.setSystemTime(Date.parse("2026-03-01T00:00:00Z"));
    await postJson("/reports", { rating: 2 });
    const list = await call("/reports", { headers: readHeaders }, readEnv);
    expect(await list.json()).toEqual([{ receivedAt: Date.parse("2026-03-01T00:00:00Z"), report: { rating: 2 } }]);
  });
});
