import { fromBase64Url } from "../lib/bytes";
import { HttpError, json } from "../lib/http";
import { type JsonObject, keyField, parseObject } from "../lib/validate";
import type { Call, Member } from "./call";

// Every admin decision is a record signed with the deciding member's key. The server keeps the
// ordered list and hands it out; the phones check it, because a server could lie. The server
// checks too, so a record that no phone would accept is not stored.
const ACTIONS = ["approve", "remove", "make-admin", "remove-admin"];
const SIGNATURE_PATTERN = /^[\w-]{86}$/;
const COMMUNITY_IN_PATH = /^\/c\/([\w-]{22})/;

// A type alias, not an interface: the SQL reader wants a plain record shape.
export type AdminRecord = {
  seq: number;
  action: string;
  subject: string;
  signer: string;
  signature: string;
};

// The text that is signed; the phones build it the same way (community/AdminRecord.kt).
function recordText(communityId: string, record: AdminRecord): string {
  return `chirkut-admin-record\n${communityId}\n${record.seq}\n${record.action}\n${record.subject}\n${record.signer}`;
}

export function listRecords(sql: SqlStorage): AdminRecord[] {
  return sql
    .exec<AdminRecord>("SELECT seq, action, subject, signer, signature FROM admin_records ORDER BY seq")
    .toArray();
}

function nextSeq(sql: SqlStorage): number {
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

function signatureText(value: unknown): string {
  if (typeof value !== "string" || !SIGNATURE_PATTERN.test(value)) {
    throw new HttpError(400, "record signature must be 64 bytes as base64url");
  }
  return value;
}

function parseRecord(value: unknown): AdminRecord {
  if (typeof value !== "object" || value === null || Array.isArray(value)) {
    throw new HttpError(400, "record must be a JSON object");
  }
  const fields = value as JsonObject;
  return {
    seq: wholeNumber(fields.seq),
    action: knownAction(fields.action),
    subject: keyField(fields, "subject"),
    signer: keyField(fields, "signer"),
    signature: signatureText(fields.signature),
  };
}

async function signatureHolds(call: Call, record: AdminRecord): Promise<boolean> {
  const communityId = COMMUNITY_IN_PATH.exec(new URL(call.request.url).pathname)?.[1] ?? "";
  try {
    const key = await crypto.subtle.importKey("raw", fromBase64Url(record.signer), "Ed25519", false, ["verify"]);
    const text = new TextEncoder().encode(recordText(communityId, record));
    return await crypto.subtle.verify("Ed25519", key, fromBase64Url(record.signature), text);
  } catch {
    return false;
  }
}

async function checkedRecord(call: Call, member: Member, value: unknown): Promise<AdminRecord> {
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
    "INSERT INTO admin_records (seq, action, subject, signer, signature) VALUES (?, ?, ?, ?, ?)",
    record.seq,
    record.action,
    record.subject,
    record.signer,
    record.signature,
  );
}

// The founder signs themselves in once, right after the setup. A community made before records
// existed is taken up the same way, while it has one admin.
export async function addFirstRecord(call: Call, member: Member): Promise<Response> {
  const record = await checkedRecord(call, member, parseObject(call.body).record);
  const admins = call.sql.exec<{ total: number }>("SELECT count(*) AS total FROM members WHERE role = 'admin'").one().total;
  if (nextSeq(call.sql) !== 0 || admins !== 1) {
    throw new HttpError(409, "the first record is only taken from a community with one admin and no records");
  }
  if (record.seq !== 0 || record.action !== "make-admin" || record.subject !== record.signer) {
    throw new HttpError(400, "the first record must make its signer an admin");
  }
  keepRecord(call.sql, record);
  return json({ ok: true }, 201);
}
