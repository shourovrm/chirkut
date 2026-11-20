import { HttpError } from "./http";

// Only these keys are accepted, so nothing that identifies a person can be sent by mistake.
const ALLOWED_KEYS = new Set([
  "duration",
  "connectionKind",
  "packetsLost",
  "jitter",
  "roundTripTime",
  "reconnects",
  "endReason",
  "rating",
  "problems",
  "phoneModel",
  "androidVersion",
  "networkType",
  "appVersion",
]);
const MAX_TEXT_LENGTH = 200;

export function validateReport(report: Record<string, unknown>): Record<string, string | number | boolean> {
  const entries = Object.entries(report);
  if (entries.length === 0) throw new HttpError(400, "report is empty");
  for (const [key, value] of entries) {
    if (!ALLOWED_KEYS.has(key)) throw new HttpError(400, `key not allowed: ${key.slice(0, 40)}`);
    const isText = typeof value === "string" && value.length <= MAX_TEXT_LENGTH;
    const isNumber = typeof value === "number" && Number.isFinite(value);
    if (!isText && !isNumber && typeof value !== "boolean") {
      throw new HttpError(400, `value of ${key} must be a number, a boolean or text up to ${MAX_TEXT_LENGTH} characters`);
    }
  }
  return report as Record<string, string | number | boolean>;
}
