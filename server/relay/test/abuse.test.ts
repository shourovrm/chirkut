import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { WAKES_PER_ADDRESS_PER_HOUR, WAKE_CALLS_PER_IP_PER_MINUTE, REPORTS_PER_IP_PER_HOUR } from "../src/limits";
import { call, mockGoogle } from "./helpers";

let counter = 0;
let ADDRESS = "";

beforeEach(() => {
  vi.useFakeTimers({ toFake: ["Date"] });
  vi.setSystemTime(new Date("2099-12-01T10:00:00Z"));
  // Far in the future: an alarm set in the real past would fire at once. Durable Object
  // storage outlives a test, so each test uses addresses and callers of its own.
  ADDRESS = `abuse-token_${counter++}:bbb-111`;
});
afterEach(() => {
  vi.useRealTimers();
  vi.restoreAllMocks();
});

function wakeFrom(ip: string, pushAddress: string) {
  return call("/wake", { method: "POST", headers: { "CF-Connecting-IP": ip }, body: JSON.stringify({ pushAddress }) });
}

describe("wake flood", () => {
  it("refuses one address after its hourly limit, with a Retry-After, while another address works", async () => {
    mockGoogle();
    const ip = `address-flood-${counter}`;
    for (let wakes = 0; wakes < WAKES_PER_ADDRESS_PER_HOUR; wakes++) {
      expect([200, 202]).toContain((await wakeFrom(ip, ADDRESS)).status);
      vi.setSystemTime(Date.now() + 11_000);
    }
    const refused = await wakeFrom(ip, ADDRESS);
    expect(refused.status).toBe(429);
    expect(Number(refused.headers.get("Retry-After"))).toBeGreaterThan(0);
    expect(await refused.json()).toEqual({ error: expect.any(String) });

    expect((await wakeFrom(ip, `other-${ADDRESS}`)).status).toBe(200);
  });

  it("allows the address again when the hour is over", async () => {
    mockGoogle();
    const ip = `address-hour-${counter}`;
    for (let wakes = 0; wakes <= WAKES_PER_ADDRESS_PER_HOUR; wakes++) {
      await wakeFrom(ip, ADDRESS);
    }
    expect((await wakeFrom(ip, ADDRESS)).status).toBe(429);
    vi.setSystemTime(Date.now() + 3_600_001);
    expect((await wakeFrom(ip, ADDRESS)).status).toBe(200);
  });

});

describe("wake flood from one caller", () => {
  it("refuses one caller after its limit for a minute, while another caller works", async () => {
    mockGoogle();
    const flooder = `flooder-${counter}`;
    for (let wakes = 0; wakes < WAKE_CALLS_PER_IP_PER_MINUTE; wakes++) {
      expect((await wakeFrom(flooder, `${wakes}-${ADDRESS}`)).status).toBe(200);
    }
    const refused = await wakeFrom(flooder, `fresh-${ADDRESS}`);
    expect(refused.status).toBe(429);
    expect(refused.headers.get("Retry-After")).not.toBeNull();

    expect((await wakeFrom(`calm-${counter}`, `fresh-${ADDRESS}`)).status).toBe(200);
    vi.setSystemTime(Date.now() + 61_000);
    expect((await wakeFrom(flooder, `later-${ADDRESS}`)).status).toBe(200);
  });

  it("counts requests that are refused for their content", async () => {
    mockGoogle();
    const flooder = `junk-${counter}`;
    for (let wakes = 0; wakes < WAKE_CALLS_PER_IP_PER_MINUTE; wakes++) {
      expect((await wakeFrom(flooder, "not an address")).status).toBe(400);
    }
    expect((await wakeFrom(flooder, ADDRESS)).status).toBe(429);
  });
});

describe("request size", () => {
  it("answers 413 for a body over 1 KB and 400 for an address over 512 characters", async () => {
    mockGoogle();
    const ip = `size-${counter}`;
    expect((await wakeFrom(ip, "a".repeat(2000))).status).toBe(413);
    expect((await wakeFrom(ip, "a".repeat(513))).status).toBe(400);
  });
});

describe("test reports", () => {
  const REPORT = JSON.stringify({ rating: 5 });

  it("are refused with 404, for sending and reading, on a relay that does not take them", async () => {
    const off = { REPORTS_ENABLED: "false", REPORTS_READ_TOKEN: "t" };
    expect((await call("/reports", { method: "POST", body: REPORT }, off)).status).toBe(404);
    expect((await call("/reports", { headers: { Authorization: "Bearer t" } }, off)).status).toBe(404);
  });

  it("are taken from one caller only so often", async () => {
    const ip = `reporter-${counter}`;
    const post = () => call("/reports", { method: "POST", headers: { "CF-Connecting-IP": ip }, body: REPORT });
    for (let reports = 0; reports < REPORTS_PER_IP_PER_HOUR; reports++) {
      expect((await post()).status).toBe(201);
    }
    expect((await post()).status).toBe(429);
  });
});
