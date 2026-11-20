import { readJsonObject } from "./body";
import { HttpError, jsonResponse } from "./http";
import { validateReport } from "./report-fields";

const MAX_BODY_BYTES = 8 * 1024;

async function sha256(text: string): Promise<ArrayBuffer> {
  return crypto.subtle.digest("SHA-256", new TextEncoder().encode(text));
}

// Hashing first gives both sides the same length, which timingSafeEqual requires.
async function isBearer(request: Request, secret: string): Promise<boolean> {
  const sent = request.headers.get("Authorization")?.match(/^Bearer (.+)$/)?.[1] ?? "";
  return crypto.subtle.timingSafeEqual(await sha256(sent), await sha256(secret));
}

export async function handleReportPost(request: Request, env: Cloudflare.Env): Promise<Response> {
  const report = validateReport(await readJsonObject(request, MAX_BODY_BYTES));
  await env.REPORT_STORE.getByName("reports").add(report);
  return jsonResponse({ ok: true }, 201);
}

export async function handleReportsGet(request: Request, env: Cloudflare.Env): Promise<Response> {
  if (!env.REPORTS_READ_TOKEN) throw new HttpError(503, "REPORTS_READ_TOKEN is not set on the relay");
  if (!(await isBearer(request, env.REPORTS_READ_TOKEN))) {
    throw new HttpError(401, "missing or wrong bearer token", { "WWW-Authenticate": "Bearer" });
  }
  return jsonResponse(await env.REPORT_STORE.getByName("reports").list());
}
