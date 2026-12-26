import { fromBase64Url } from "../lib/bytes";
import { HttpError } from "../lib/http";
import { type JsonObject, keyField, parseObject } from "../lib/validate";
import type { Call, Member } from "./call";

// Every admin decision is a record signed with the deciding member's key. The server keeps the
// ordered list and hands it out; the phones check it, because a server could lie. The server
// checks too, so a record that no phone would accept is not stored.
// bootstrap starts the records of a community that had several admins before records existed;
// add-backup names the backup home. Both carry their facts in data, which is signed with the rest.
const ACTIONS = ["approve", "remove", "make-admin", "remove-admin", "bootstrap", "add-backup"];
const DATA_MAX_CHARS = 8192;
const SIGNATURE_PATTERN = /^[\w-]{86}$/;
const COMMUNITY_IN_PATH = /^\/c\/([\w-]{22})/;

// A type alias, not an interface: the SQL reader wants a plain record shape.
export type AdminRecord = {
  seq: number;
  action: string;
  subject: string;
  signer: string;
  data: string;
  signature: string;
};

// The text that is signed; the phones build it the same way (community/AdminRecord.kt).
function recordText(communityId: string, record: AdminRecord): string {
  return `chirkut-admin-record\n${communityId}\n${record.seq}\n${record.action}\n${record.subject}\n${record.signer}\n${record.data}`;
}

export function listRecords(sql: SqlStorage): AdminRecord[] {
  return sql
    .exec<AdminRecord>("SELECT seq, action, subject, signer, data, signature FROM admin_records ORDER BY seq")
    .toArray();
}

export function nextSeq(sql: SqlStorage): number {
  return sql.exec<{ total: number }>("SELECT count(*) AS total FROM admin_records").one().total;
}

function wholeNumber(value: unknown): number {
  if (typeof value !== "number" || !Number.isInteger(value) || value < 0) {
    throw new HttpError(400, "record seq must be a whole number");
  }
  return value;
}

function knownAction(value: unknown): string {
  if (typeof value !== "string" || !ACTIONS.includes(value)) {
    throw new HttpError(400, `record action must be one of ${ACTIONS.join(", ")}`);
  }
  return value;
}

function dataText(value: unknown): string {
  if (value === undefined) return "";
  if (typeof value !== "string" || value.length > DATA_MAX_CHARS) {
    throw new HttpError(400, `record data must be text of at most ${DATA_MAX_CHARS} characters`);
  }
  return value;
}

function signatureText(value: unknown): string {
  if (typeof value !== "string" || !SIGNATURE_PATTERN.test(value)) {
    throw new HttpError(400, "record signature must be 64 bytes as base64url");
  }
  return value;
}

export function parseRecord(value: unknown): AdminRecord {
  if (typeof value !== "object" || value === null || Array.isArray(value)) {
    throw new HttpError(400, "record must be a JSON object");
  }
  const fields = value as JsonObject;
  return {
    seq: wholeNumber(fields.seq),
    action: knownAction(fields.action),
    subject: keyField(fields, "subject"),
    signer: keyField(fields, "signer"),
    data: dataText(fields.data),
    signature: signatureText(fields.signature),
  };
}

// The id the records are signed for: the community as the members know it. A backup home has
// another id in its address, so it keeps the original one, told by the first mirror.
export const ORIGIN_ID = "origin_id";

export function signedCommunityId(call: Call): string {
  const stored = call.sql.exec<{ value: string }>("SELECT value FROM meta WHERE name = ?", ORIGIN_ID).toArray()[0]?.value;
  return stored ?? COMMUNITY_IN_PATH.exec(new URL(call.request.url).pathname)?.[1] ?? "";
}

export async function signatureHolds(call: Call, record: AdminRecord, communityId = signedCommunityId(call)): Promise<boolean> {
  try {
    const key = await crypto.subtle.importKey("raw", fromBase64Url(record.signer), "Ed25519", false, ["verify"]);
    const text = new TextEncoder().encode(recordText(communityId, record));
    return await crypto.subtle.verify("Ed25519", key, fromBase64Url(record.signature), text);
  } catch {
    return false;
  }
}

export async function checkedRecord(call: Call, member: Member, value: unknown): Promise<AdminRecord> {
  const record = parseRecord(value);
  if (record.signer !== member.publicKey) {
    throw new HttpError(400, "the record must be signed by the member who asks");
  }
  if (!(await signatureHolds(call, record))) {
    throw new HttpError(400, "the record signature does not match");
  }
  return record;
}

// The record that came with a decision, checked against what the decision is. Null when the
// app sent none; the phones then show the decision as not verified.
export async function readRecord(call: Call, member: Member, action: string, subject: string): Promise<AdminRecord | null> {
  if (call.body.length === 0) return null;
  const sent = parseObject(call.body).record;
  if (sent === undefined) return null;
  const record = await checkedRecord(call, member, sent);
  if (record.action !== action || record.subject !== subject) {
    throw new HttpError(400, "the record does not describe this decision");
  }
  return record;
}

// Stores the record in the same step as the decision it belongs to, so the two never differ.
export function keepRecord(sql: SqlStorage, record: AdminRecord | null): void {
  if (record === null) return;
  if (record.seq !== nextSeq(sql)) {
    throw new HttpError(409, "another decision came first: ask again");
  }
  sql.exec(
    "INSERT INTO admin_records (seq, action, subject, signer, data, signature) VALUES (?, ?, ?, ?, ?, ?)",
    record.seq,
    record.action,
    record.subject,
    record.signer,
    record.data,
    record.signature,
  );
}

// Who started the community: the signer of record 0. Null before there are records.
function founderOf(sql: SqlStorage): string | null {
  return sql.exec<{ signer: string }>("SELECT signer FROM admin_records WHERE seq = 0").toArray()[0]?.signer ?? null;
}

// Before there are records nobody is known as the founder, and any admin may act.
export function requireFounder(sql: SqlStorage, member: Member): void {
  const founder = founderOf(sql);
  if (founder !== null && founder !== member.publicKey) {
    throw new HttpError(403, "only the founder can do this");
  }
}

// The founder can be removed or demoted only by the founder.
export function refuseFounderChange(sql: SqlStorage, member: Member, target: string): void {
  if (target === founderOf(sql) && member.publicKey !== target) {
    throw new HttpError(403, "only the founder can remove or demote the founder");
  }
}
