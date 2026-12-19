import { readJsonObject } from "./body";
import { limitCaller } from "./caller";
import { HttpError, jsonResponse } from "./http";
import { HOUR_MS, REPORTS_PER_IP_PER_HOUR, REPORT_BODY_MAX_BYTES } from "./limits";
import { validateReport } from "./report-fields";

// Only the relay that test builds use takes reports. A relay for public builds sets
// REPORTS_ENABLED to "false" and answers as if the address did not exist.
function requireReportsEnabled(env: Cloudflare.Env): void {
  if (env.REPORTS_ENABLED === "false") throw new HttpError(404, "not found");
}

async function sha256(text: string): Promise<ArrayBuffer> {
  return crypto.subtle.digest("SHA-256", new TextEncoder().encode(text));
}

// Hashing first gives both sides the same length, which timingSafeEqual requires.
async function isBearer(request: Request, secret: string): Promise<boolean> {
  const sent = request.headers.get("Authorization")?.match(/^Bearer (.+)$/)?.[1] ?? "";
  return crypto.subtle.timingSafeEqual(await sha256(sent), await sha256(secret));
}

export async function handleReportPost(request: Request, env: Cloudflare.Env): Promise<Response> {
  requireReportsEnabled(env);
  await limitCaller(request, env, { kind: "reports", limit: REPORTS_PER_IP_PER_HOUR, windowMs: HOUR_MS });
  const report = validateReport(await readJsonObject(request, REPORT_BODY_MAX_BYTES));
  await env.REPORT_STORE.getByName("reports").add(report);
  return jsonResponse({ ok: true }, 201);
}

export async function handleReportsGet(request: Request, env: Cloudflare.Env): Promise<Response> {
  requireReportsEnabled(env);
  if (!env.REPORTS_READ_TOKEN) throw new HttpError(503, "REPORTS_READ_TOKEN is not set on the relay");
  if (!(await isBearer(request, env.REPORTS_READ_TOKEN))) {
    throw new HttpError(401, "missing or wrong bearer token", { "WWW-Authenticate": "Bearer" });
  }
  return jsonResponse(await env.REPORT_STORE.getByName("reports").list());
}
