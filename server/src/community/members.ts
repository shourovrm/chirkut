import { HttpError, json } from "../lib/http";
import { PROFILE_MAX_CHARS, PUSH_ADDRESS_MAX_CHARS } from "../lib/limits";
import { base64urlField, keyField, parseObject, textField } from "../lib/validate";
import { pendingBackup } from "./backup";
import type { Call, Member, Role } from "./call";
import { plannedDeletion } from "./deletion";
import { dropGuestsOf } from "./guests";
import { communityName } from "./name";
import { keepRecord, listRecords, readRecord, refuseFounderChange } from "./records";

export function roleOf(sql: SqlStorage, publicKey: string): Role | "pending" | null {
  const rows = sql.exec<{ role: Role | "pending" }>("SELECT role FROM members WHERE public_key = ?", publicKey).toArray();
  return rows[0]?.role ?? null;
}

function countAdmins(sql: SqlStorage): number {
  return sql.exec<{ total: number }>("SELECT count(*) AS total FROM members WHERE role = 'admin'").one().total;
}

function requireAnotherAdmin(sql: SqlStorage): void {
  if (countAdmins(sql) <= 1) {
    throw new HttpError(409, "a community must keep at least one admin");
  }
}

export function listMembers(call: Call, member: Member): Response {
  const rows = call.sql
    .exec<{ public_key: string; role: string; profile: string }>("SELECT public_key, role, profile FROM members ORDER BY rowid")
    .toArray();
  const members = rows
    .filter((row) => row.role !== "pending")
    .map((row) => ({ key: row.public_key, role: row.role, profile: row.profile }));
  const records = listRecords(call.sql);
  const name = communityName(call.sql);
  // JSON leaves out what is undefined: no planned deletion, no waiting backup request.
  const deletion = plannedDeletion(call.sql) ?? undefined;
  if (member.role !== "admin") {
    return json({ name, members, records, deletion });
  }
  const waiting = rows.filter((row) => row.role === "pending").map((row) => ({ key: row.public_key, profile: row.profile }));
  const copyAskedBy = pendingBackup(call.sql)?.by;
  return json({ name, members, waiting, records, deletion, copyAskedBy });
}

export async function approveMember(call: Call, member: Member): Promise<Response> {
  const record = await readRecord(call, member, "approve", call.params.key);
  // One step: a record that cannot be kept undoes the approval.
  call.state.storage.transactionSync(() => {
    keepRecord(call.sql, record);
    const approved = call.sql
      .exec("UPDATE members SET role = 'member' WHERE public_key = ? AND role = 'pending' RETURNING public_key", call.params.key)
      .toArray();
    if (approved.length === 0) {
      throw new HttpError(404, "nobody is waiting with that key");
    }
  });
  return json({ ok: true });
}

export async function removeMember(call: Call, member: Member): Promise<Response> {
  const target = call.params.key;
  if (member.role !== "admin" && member.publicKey !== target) {
    throw new HttpError(403, "only an admin can remove another member");
  }
  refuseFounderChange(call.sql, member, target);
  const record = await readRecord(call, member, "remove", target);
  const role = roleOf(call.sql, target);
  if (role === null) {
    throw new HttpError(404, "no such member");
  }
  if (role === "admin") {
    requireAnotherAdmin(call.sql);
  }
  keepRecord(call.sql, record);
  call.sql.exec("DELETE FROM members WHERE public_key = ?", target);
  call.sql.exec("DELETE FROM messages WHERE recipient = ?", target);
  call.sql.exec("DELETE FROM mailbox_rate WHERE recipient = ?", target);
  call.sql.exec("DELETE FROM key_packages WHERE owner = ?", target);
  call.sql.exec("DELETE FROM last_resort_key_packages WHERE owner = ?", target);
  call.sql.exec("DELETE FROM key_package_takes WHERE owner = ? OR taker = ?", target, target);
  dropGuestsOf(call.sql, target);
  for (const socket of call.state.getWebSockets(target)) {
    socket.close(1000, "removed");
  }
  return json({ ok: true });
}

export async function setRole(call: Call, member: Member): Promise<Response> {
  const target = call.params.key;
  const role = parseObject(call.body).role;
  if (role !== "admin" && role !== "member") {
    throw new HttpError(400, "role must be 'admin' or 'member'");
  }
  refuseFounderChange(call.sql, member, target);
  const current = roleOf(call.sql, target);
  if (current !== "admin" && current !== "member") {
    throw new HttpError(404, "no such member");
  }
  if (current === "admin" && role === "member") {
    requireAnotherAdmin(call.sql);
  }
  keepRecord(call.sql, await readRecord(call, member, role === "admin" ? "make-admin" : "remove-admin", target));
  call.sql.exec("UPDATE members SET role = ? WHERE public_key = ?", role, target);
  return json({ ok: true });
}

export function updateMe(call: Call, member: Member): Response {
  const body = parseObject(call.body);
  const changes = ["profile", "deliveryTokenHash", "pushAddress"].filter((name) => name in body);
  if (changes.length === 0) {
    throw new HttpError(400, "send at least one of profile, deliveryTokenHash, pushAddress");
  }
  // Validate everything before writing anything.
  const profile = "profile" in body ? base64urlField(body, "profile", PROFILE_MAX_CHARS) : null;
  const tokenHash = "deliveryTokenHash" in body ? keyField(body, "deliveryTokenHash") : null;
  const pushAddress = "pushAddress" in body ? textField(body, "pushAddress", PUSH_ADDRESS_MAX_CHARS) : null;
  if (profile !== null) {
    call.sql.exec("UPDATE members SET profile = ? WHERE public_key = ?", profile, member.publicKey);
  }
  if (tokenHash !== null) {
    call.sql.exec("UPDATE members SET token_hash = ? WHERE public_key = ?", tokenHash, member.publicKey);
  }
  if (pushAddress !== null) {
    call.sql.exec("UPDATE members SET push_address = ? WHERE public_key = ?", pushAddress, member.publicKey);
  }
  return json({ ok: true });
}
