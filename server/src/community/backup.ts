import { HttpError, json } from "../lib/http";
import { PROFILE_MAX_CHARS } from "../lib/limits";
import { base64urlValue, keyField, parseObject } from "../lib/validate";
import type { Call, Member } from "./call";
import { plannedDeletion } from "./deletion";
import { INVITE_HASH } from "./invites";
import { type AdminRecord, ORIGIN_ID, checkedRecord, keepRecord, nextSeq, parseRecord, signatureHolds, signedCommunityId } from "./records";

// A backup home is a second Chirkut server that holds a copy of the community. The server
// never talks to it: admin phones write to both. The main server only keeps the owner's yes.
const BACKUP_REQUEST = "backup_request";
const BACKUP_APPROVED = "backup_approved";
const ADDRESS_PATTERN = /^https:\/\/[^/\s#?]+\/c\/[\w-]{22}$/;
const INVITE_VALUE_PATTERN = /^[\w-]{43}:\d+(:\d+)?$/;
const KEY_PATTERN = /^[\w-]{43}$/;
export const MIRROR_MAX_BYTES = 1024 * 1024;

export interface BackupRequest {
  address: string;
  by: string;
}

function storedValue(sql: SqlStorage, name: string): string | undefined {
  return sql.exec<{ value: string }>("SELECT value FROM meta WHERE name = ?", name).toArray()[0]?.value;
}

function countAdmins(sql: SqlStorage): number {
  return sql.exec<{ total: number }>("SELECT count(*) AS total FROM members WHERE role = 'admin'").one().total;
}

// What the owner's page shows: the backup an admin asked for and has not been answered yet.
export function pendingBackup(sql: SqlStorage): BackupRequest | null {
  const stored = storedValue(sql, BACKUP_REQUEST);
  return stored === undefined ? null : (JSON.parse(stored) as BackupRequest);
}

export function decideBackup(sql: SqlStorage, approve: boolean): void {
  const request = pendingBackup(sql);
  if (request === null) {
    throw new HttpError(404, "no backup waits for an answer");
  }
  sql.exec("DELETE FROM meta WHERE name = ?", BACKUP_REQUEST);
  if (approve) {
    sql.exec("INSERT OR REPLACE INTO meta (name, value) VALUES (?, ?)", BACKUP_APPROVED, request.address);
  }
}

// An admin asks for a backup home. It needs two admins, so one person cannot take the
// community away alone, and the owner's yes. A community that is to be deleted needs neither:
// whoever is an admin then may save it.
export function requestBackup(call: Call, member: Member): Response {
  const address = parseObject(call.body).address;
  if (typeof address !== "string" || !ADDRESS_PATTERN.test(address)) {
    throw new HttpError(400, "address must be https://host/c/{community}");
  }
  const ending = plannedDeletion(call.sql) !== null;
  if ((!ending && countAdmins(call.sql) < 2) || nextSeq(call.sql) === 0) {
    throw new HttpError(409, "a backup needs at least two admins and the signed records");
  }
  if (ending) {
    call.sql.exec("DELETE FROM meta WHERE name = ?", BACKUP_REQUEST);
    call.sql.exec("INSERT OR REPLACE INTO meta (name, value) VALUES (?, ?)", BACKUP_APPROVED, address);
    return json({ status: "approved" }, 202);
  }
  const request: BackupRequest = { address, by: member.publicKey };
  call.sql.exec("INSERT OR REPLACE INTO meta (name, value) VALUES (?, ?)", BACKUP_REQUEST, JSON.stringify(request));
  call.sql.exec("DELETE FROM meta WHERE name = ?", BACKUP_APPROVED);
  return json({ status: "waiting" }, 202);
}

export function backupStatus(call: Call): Response {
  const approved = storedValue(call.sql, BACKUP_APPROVED);
  if (approved !== undefined) return json({ status: "approved", address: approved });
  const request = pendingBackup(call.sql);
  return request === null ? json({ status: "none" }) : json({ status: "waiting", address: request.address });
}

function keyList(text: string): string[] {
  const keys = text === "" ? [] : text.split(",");
  if (!keys.every((key) => KEY_PATTERN.test(key))) {
    throw new HttpError(400, "bootstrap data must list keys");
  }
  return keys;
}

function checkGenesis(call: Call, record: AdminRecord): void {
  if (nextSeq(call.sql) !== 0 || countAdmins(call.sql) !== 1) {
    throw new HttpError(409, "the first record is only taken from a community with one admin and no records");
  }
  if (record.seq !== 0 || record.subject !== record.signer) {
    throw new HttpError(400, "the first record must make its signer an admin");
  }
}

// The data is "admin keys|member keys": everyone listed when the records start.
function checkBootstrap(call: Call, record: AdminRecord): void {
  if (nextSeq(call.sql) !== 0) {
    throw new HttpError(409, "the community has records already");
  }
  const [admins, members, ...extra] = record.data.split("|");
  if (record.seq !== 0 || record.subject !== record.signer || members === undefined || extra.length > 0) {
    throw new HttpError(400, "a bootstrap record is number 0, for its signer, and lists admins and members");
  }
  if (!keyList(admins).includes(record.signer)) {
    throw new HttpError(400, "a bootstrap record must list its signer among the admins");
  }
  keyList(members);
}

function checkBackup(call: Call, record: AdminRecord): void {
  if (record.subject !== record.signer) {
    throw new HttpError(400, "a backup record is for its signer");
  }
  if (record.data !== storedValue(call.sql, BACKUP_APPROVED)) {
    throw new HttpError(403, "the owner of this server has not approved that backup");
  }
}

// Records that are not the answer to one decision come here: the founder's first record, a
// bootstrap of a community from before records, and the backup home once its owner agreed.
export async function addRecord(call: Call, member: Member): Promise<Response> {
  const record = await checkedRecord(call, member, parseObject(call.body).record);
  if (record.action === "make-admin") {
    checkGenesis(call, record);
  } else if (record.action === "bootstrap") {
    checkBootstrap(call, record);
  } else if (record.action === "add-backup") {
    checkBackup(call, record);
  } else {
    throw new HttpError(400, "this record is sent with the decision it belongs to");
  }
  keepRecord(call.sql, record);
  if (record.action === "add-backup") {
    call.sql.exec("DELETE FROM meta WHERE name = ?", BACKUP_APPROVED);
  }
  return json({ ok: true }, 201);
}

interface MirroredMember {
  key: string;
  role: string;
  profile: string;
}

function mirroredMember(item: unknown): MirroredMember {
  const fields = (typeof item === "object" && item !== null ? item : {}) as Record<string, unknown>;
  if (fields.role !== "admin" && fields.role !== "member") {
    throw new HttpError(400, "a role is admin or member");
  }
  return { key: keyField(fields, "key"), role: fields.role, profile: base64urlValue(fields.profile, "profile", PROFILE_MAX_CHARS) };
}

function mirroredMembers(value: unknown): MirroredMember[] {
  if (!Array.isArray(value) || value.length === 0) {
    throw new HttpError(400, "members must be a list");
  }
  return value.map(mirroredMember);
}

// The records sent must contain the ones held, then add to them; each one is checked.
async function newMirroredRecords(call: Call, value: unknown, communityId: string): Promise<AdminRecord[]> {
  if (!Array.isArray(value)) {
    throw new HttpError(400, "records must be a list");
  }
  const records = value.map(parseRecord);
  const held = call.sql.exec<{ signature: string }>("SELECT signature FROM admin_records ORDER BY seq").toArray();
  if (records.length < held.length) {
    throw new HttpError(409, "the records are fewer than the ones held here");
  }
  for (const [seq, record] of records.entries()) {
    const continues = record.seq === seq && (seq >= held.length || held[seq].signature === record.signature);
    if (!continues || !(await signatureHolds(call, record, communityId))) {
      throw new HttpError(409, "the records do not continue the ones held here");
    }
  }
  return records.slice(held.length);
}

function replaceMembers(call: Call, members: MirroredMember[]): void {
  for (const listed of members) {
    call.sql.exec(
      "INSERT INTO members (public_key, role, profile) VALUES (?, ?, ?) ON CONFLICT (public_key) DO UPDATE SET role = excluded.role, profile = excluded.profile",
      listed.key,
      listed.role,
      listed.profile,
    );
  }
  const kept = members.map((listed) => listed.key);
  const marks = kept.map(() => "?").join(", ");
  call.sql.exec(`DELETE FROM messages WHERE recipient NOT IN (${marks})`, ...kept);
  call.sql.exec(`DELETE FROM members WHERE public_key NOT IN (${marks})`, ...kept);
}

// The id of the community as members know it, which stays the same on every home of it.
function originalId(call: Call, sent: unknown): string {
  if (typeof sent !== "string" || !/^[\w-]{22}$/.test(sent)) {
    throw new HttpError(400, "community must be the 22 character community id");
  }
  if (signedCommunityId(call) !== sent && nextSeq(call.sql) > 0) {
    throw new HttpError(409, "this server holds another community under that address");
  }
  return sent;
}

// An admin phone makes this server's copy equal to the main server's: members with their sealed
// profiles and roles, the signed records and the open invite. It is how a backup home is kept.
export async function mirror(call: Call, member: Member): Promise<Response> {
  const body = parseObject(call.body);
  const members = mirroredMembers(body.members);
  const communityId = originalId(call, body.community);
  const added = await newMirroredRecords(call, body.records, communityId);
  const invite = body.invite;
  if (invite !== undefined && (typeof invite !== "string" || !INVITE_VALUE_PATTERN.test(invite))) {
    throw new HttpError(400, "invite is not an invite value");
  }
  if (!members.some((listed) => listed.key === member.publicKey && listed.role === "admin")) {
    throw new HttpError(409, "the list must keep the admin who sends it");
  }
  call.state.storage.transactionSync(() => {
    call.sql.exec("INSERT OR REPLACE INTO meta (name, value) VALUES (?, ?)", ORIGIN_ID, communityId);
    replaceMembers(call, members);
    added.forEach((record) => keepRecord(call.sql, record));
    if (invite !== undefined) {
      call.sql.exec("INSERT OR REPLACE INTO meta (name, value) VALUES (?, ?)", INVITE_HASH, invite);
    }
  });
  return json({ ok: true });
}
