import { runDurableObjectAlarm, runInDurableObject } from "cloudflare:test";
import { env as bindings } from "cloudflare:workers";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { limiterName } from "../src/wake";
import { call, makeServiceAccount, mockGoogle, postJson } from "./helpers";

let counter = 0;
let ADDRESS = "";

beforeEach(() => {
  vi.useFakeTimers({ toFake: ["Date"] });
  // Durable Object storage outlives a test, so each test wakes an address of its own.
  ADDRESS = `fcm-token_${counter++}:bbb-111`;
});
afterEach(() => {
  vi.useRealTimers();
  vi.restoreAllMocks();
});

function decode(part: string) {
  return JSON.parse(atob(part.replace(/-/g, "+").replace(/_/g, "/")));
}

async function wake(address = ADDRESS) {
  const { secret } = await makeServiceAccount();
  return { secret, response: await postJson("/wake", { pushAddress: address }, { FCM_SERVICE_ACCOUNT: secret }) };
}

describe("POST /wake request", () => {
  it("sends one empty high-priority message with a signed token", async () => {
    const google = mockGoogle();
    const { secret, publicKey } = await makeServiceAccount();
    const response = await postJson("/wake", { pushAddress: ADDRESS }, { FCM_SERVICE_ACCOUNT: secret });

    expect(response.status).toBe(200);
    expect(google.messageRequests).toHaveLength(1);
    const { request, body } = google.messageRequests[0];
    expect(request.headers.get("Authorization")).toBe("Bearer token-1");
    expect(body).toEqual({ message: { token: ADDRESS, data: {}, android: { priority: "HIGH" } } });

    const form = await google.tokenRequests[0].formData();
    expect(form.get("grant_type")).toBe("urn:ietf:params:oauth:grant-type:jwt-bearer");
    const [header, claims, signature] = (form.get("assertion") as string).split(".");
    expect(decode(header)).toEqual({ alg: "RS256", typ: "JWT" });
    expect(decode(claims)).toMatchObject({
      iss: "relay@demo.iam.gserviceaccount.com",
      scope: "https://www.googleapis.com/auth/firebase.messaging",
      aud: "https://oauth2.googleapis.com/token",
    });
    const signatureBytes = Uint8Array.from(atob(signature.replace(/-/g, "+").replace(/_/g, "/")), (c) => c.charCodeAt(0));
    const valid = await crypto.subtle.verify(
      "RSASSA-PKCS1-v1_5",
      publicKey,
      signatureBytes,
      new TextEncoder().encode(`${header}.${claims}`),
    );
    expect(valid).toBe(true);
  });

});

describe("POST /wake access token", () => {
  it("reuses the access token until shortly before it expires", async () => {
    vi.setSystemTime(new Date("2026-11-20T10:00:00Z"));
    const google = mockGoogle({ expiresIn: 3600 });
    const { secret } = await makeServiceAccount();
    const env = { FCM_SERVICE_ACCOUNT: secret };

    await postJson("/wake", { pushAddress: `one-${ADDRESS}` }, env);
    await postJson("/wake", { pushAddress: `two-${ADDRESS}` }, env);
    expect(google.tokenRequests).toHaveLength(1);

    vi.setSystemTime(new Date("2026-11-20T10:59:30Z"));
    await postJson("/wake", { pushAddress: `three-${ADDRESS}` }, env);
    expect(google.tokenRequests).toHaveLength(2);
    expect(google.messageRequests[2].request.headers.get("Authorization")).toBe("Bearer token-2");
  });

  it("answers 502 when the token exchange fails", async () => {
    mockGoogle({ tokenStatus: 500 });
    const { response } = await wake();
    expect(response.status).toBe(502);
  });
});

describe("POST /wake relay secret", () => {
  it("answers 503 when the secret is missing", async () => {
    const google = mockGoogle();
    const response = await postJson("/wake", { pushAddress: ADDRESS }, { FCM_SERVICE_ACCOUNT: undefined });
    expect(response.status).toBe(503);
    expect(await response.json()).toEqual({ error: expect.stringContaining("FCM_SERVICE_ACCOUNT") });
    expect(google.messageRequests).toHaveLength(0);
  });

  it("answers 503 when the secret is not a service account key", async () => {
    mockGoogle();
    const response = await postJson("/wake", { pushAddress: ADDRESS }, { FCM_SERVICE_ACCOUNT: "{}" });
    expect(response.status).toBe(503);
  });

  it("does not use up the allowance while the secret is missing", async () => {
    mockGoogle();
    await postJson("/wake", { pushAddress: ADDRESS }, { FCM_SERVICE_ACCOUNT: undefined });
    expect((await wake()).response.status).toBe(200);
  });

});

describe("POST /wake input", () => {
  it.each([
    ["no address", {}],
    ["a number", { pushAddress: 5 }],
    ["an empty address", { pushAddress: "" }],
    ["odd characters", { pushAddress: "a b/../c" }],
  ])("answers 400 for %s", async (_name, body) => {
    mockGoogle();
    const { secret } = await makeServiceAccount();
    const response = await postJson("/wake", body, { FCM_SERVICE_ACCOUNT: secret });
    expect(response.status).toBe(400);
    expect(await response.json()).toEqual({ error: expect.any(String) });
  });

  it("answers 400 for a body that is not a JSON object", async () => {
    expect((await call("/wake", { method: "POST", body: "nope" })).status).toBe(400);
    expect((await call("/wake", { method: "POST", body: "[]" })).status).toBe(400);
  });

  it("answers 413 for a body over 4 KB", async () => {
    const response = await call("/wake", { method: "POST", body: JSON.stringify({ pushAddress: "a".repeat(5000) }) });
    expect(response.status).toBe(413);
  });

  it("answers 405 to other methods and 404 to other paths", async () => {
    expect((await call("/wake")).status).toBe(405);
    expect((await call("/elsewhere")).status).toBe(404);
  });

});

describe("POST /wake push service", () => {
  it("answers 410 when the push service says the address is gone", async () => {
    mockGoogle({
      messageStatus: 404,
      messageBody: { error: { status: "NOT_FOUND", details: [{ errorCode: "UNREGISTERED" }] } },
    });
    const { response } = await wake();
    expect(response.status).toBe(410);
  });

  it("answers 502 for other push service failures, without echoing them", async () => {
    mockGoogle({ messageStatus: 404, messageBody: { error: { status: "NOT_FOUND", message: "project missing" } } });
    const { response } = await wake();
    expect(response.status).toBe(502);
    expect(JSON.stringify(await response.json())).not.toContain("project missing");
  });
});

async function limiterOf(address: string) {
  return bindings.WAKE_LIMITER.getByName(await limiterName(address));
}

describe("wake held within 10 seconds", () => {
  it("holds a second wake within 10 seconds and sends it when the gap ends", async () => {
    vi.setSystemTime(new Date("2026-11-20T10:00:00Z"));
    const google = mockGoogle();
    // The configured secret, which the Durable Object sending a held wake-up also reads.
    const relayEnv = {};

    expect((await postJson("/wake", { pushAddress: ADDRESS }, relayEnv)).status).toBe(200);
    vi.setSystemTime(new Date("2026-11-20T10:00:04Z"));
    expect((await postJson("/wake", { pushAddress: ADDRESS }, relayEnv)).status).toBe(202);
    expect(google.messageRequests).toHaveLength(1);

    vi.setSystemTime(new Date("2026-11-20T10:00:10Z"));
    expect(await runDurableObjectAlarm(await limiterOf(ADDRESS))).toBe(true);
    expect(google.messageRequests).toHaveLength(2);
    expect(google.messageRequests[1].body.message.token).toBe(ADDRESS);
  });

  it("sends several held wake-ups as one", async () => {
    vi.setSystemTime(new Date("2026-11-20T10:00:00Z"));
    const google = mockGoogle();
    // The configured secret, which the Durable Object sending a held wake-up also reads.
    const relayEnv = {};

    await postJson("/wake", { pushAddress: ADDRESS }, relayEnv);
    vi.setSystemTime(new Date("2026-11-20T10:00:02Z"));
    await postJson("/wake", { pushAddress: ADDRESS }, relayEnv);
    vi.setSystemTime(new Date("2026-11-20T10:00:05Z"));
    expect((await postJson("/wake", { pushAddress: ADDRESS }, relayEnv)).status).toBe(202);

    vi.setSystemTime(new Date("2026-11-20T10:00:10Z"));
    await runDurableObjectAlarm(await limiterOf(ADDRESS));
    expect(google.messageRequests).toHaveLength(2);
  });

});

async function wakeAt(time: string, urgent?: unknown): Promise<number> {
  vi.setSystemTime(new Date(time));
  return (await postJson("/wake", { pushAddress: ADDRESS, urgent }, {})).status;
}

describe("urgent wake", () => {
  it("is sent at once 1 second after another wake, and takes a held one with it", async () => {
    const google = mockGoogle();
    expect(await wakeAt("2026-11-20T10:00:00Z")).toBe(200);
    expect(await wakeAt("2026-11-20T10:00:00.500Z")).toBe(202);
    expect(await wakeAt("2026-11-20T10:00:01Z", true)).toBe(200);
    expect(google.messageRequests).toHaveLength(2);

    vi.setSystemTime(new Date("2026-11-20T10:00:10Z"));
    await runDurableObjectAlarm(await limiterOf(ADDRESS));
    expect(google.messageRequests).toHaveLength(2);
  });

  it("is held for the rest of the second, ahead of an ordinary held one", async () => {
    const google = mockGoogle();
    // An alarm set in the real past would fire at once, so this happens in the future.
    expect(await wakeAt("2099-11-20T10:00:00Z")).toBe(200);
    expect(await wakeAt("2099-11-20T10:00:00.200Z")).toBe(202);
    expect(await wakeAt("2099-11-20T10:00:00.500Z", true)).toBe(202);
    const due = await runInDurableObject(await limiterOf(ADDRESS), (_limiter, state) => state.storage.getAlarm());
    expect(due).toBe(Date.parse("2099-11-20T10:00:01Z"));
    expect(google.messageRequests).toHaveLength(1);
  });

  it("answers 400 when urgent is not true or false", async () => {
    mockGoogle();
    expect(await wakeAt("2026-11-20T10:00:00Z", "yes")).toBe(400);
  });
});

describe("wake rate limit", () => {
  it("sends at once again once 10 seconds have passed", async () => {
    vi.setSystemTime(new Date("2026-11-20T10:00:00Z"));
    const google = mockGoogle();
    // The configured secret, which the Durable Object sending a held wake-up also reads.
    const relayEnv = {};

    expect((await postJson("/wake", { pushAddress: ADDRESS }, relayEnv)).status).toBe(200);
    vi.setSystemTime(new Date("2026-11-20T10:00:10Z"));
    expect((await postJson("/wake", { pushAddress: ADDRESS }, relayEnv)).status).toBe(200);
    expect(google.messageRequests).toHaveLength(2);
  });

  it("limits each address separately", async () => {
    mockGoogle();
    // The configured secret, which the Durable Object sending a held wake-up also reads.
    const relayEnv = {};
    expect((await postJson("/wake", { pushAddress: `one-${ADDRESS}` }, relayEnv)).status).toBe(200);
    expect((await postJson("/wake", { pushAddress: `two-${ADDRESS}` }, relayEnv)).status).toBe(200);
  });
});
