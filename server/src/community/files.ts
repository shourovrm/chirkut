import { randomToken } from "../lib/bytes";
import { HttpError, json } from "../lib/http";
import { FILES_PER_COMMUNITY_MAX_BYTES, FILES_PER_MEMBER_MAX_BYTES, FILE_CHUNK_BYTES } from "../lib/limits";
import type { Call, Member } from "./call";
import { scheduleCleanup } from "./cleanup";

function storedBytes(sql: SqlStorage, where: string, ...values: string[]): number {
  return sql.exec<{ total: number }>(`SELECT coalesce(sum(size), 0) AS total FROM file_owners ${where}`, ...values).one().total;
}

function requireRoomForFile(call: Call, member: Member): void {
  const size = call.body.length;
  if (storedBytes(call.sql, "WHERE owner = ?", member.publicKey) + size > FILES_PER_MEMBER_MAX_BYTES) {
    throw new HttpError(413, "you have stored as many files as you may keep; they are deleted after 30 days");
  }
  if (storedBytes(call.sql, "") + size > FILES_PER_COMMUNITY_MAX_BYTES) {
    throw new HttpError(413, "the community has no room for more files until older ones are deleted");
  }
}

export async function uploadFile(call: Call, member: Member): Promise<Response> {
  if (call.body.length === 0) {
    throw new HttpError(400, "file is empty");
  }
  requireRoomForFile(call, member);
  const id = randomToken(16);
  call.sql.exec("INSERT INTO files (id, created_at) VALUES (?, ?)", id, Date.now());
  call.sql.exec("INSERT INTO file_owners (file_id, owner, size) VALUES (?, ?, ?)", id, member.publicKey, call.body.length);
  for (let start = 0, seq = 0; start < call.body.length; start += FILE_CHUNK_BYTES, seq++) {
    const chunk = call.body.slice(start, start + FILE_CHUNK_BYTES);
    call.sql.exec("INSERT INTO file_chunks (file_id, seq, data) VALUES (?, ?, ?)", id, seq, chunk.buffer);
  }
  await scheduleCleanup(call.state);
  return json({ id }, 201);
}

export function downloadFile(call: Call): Response {
  const id = call.params.id;
  if (call.sql.exec("SELECT 1 FROM files WHERE id = ?", id).toArray().length === 0) {
    throw new HttpError(404, "no such file");
  }
  const chunks = call.sql
    .exec<{ data: ArrayBuffer }>("SELECT data FROM file_chunks WHERE file_id = ? ORDER BY seq", id)
    .toArray()
    .map((row) => new Uint8Array(row.data));
  const file = new Uint8Array(chunks.reduce((total, chunk) => total + chunk.length, 0));
  let offset = 0;
  for (const chunk of chunks) {
    file.set(chunk, offset);
    offset += chunk.length;
  }
  return new Response(file, { headers: { "Content-Type": "application/octet-stream", "Cache-Control": "no-store" } });
}
