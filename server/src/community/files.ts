import { randomToken } from "../lib/bytes";
import { HttpError, json } from "../lib/http";
import { FILE_CHUNK_BYTES } from "../lib/limits";
import type { Call } from "./call";
import { scheduleCleanup } from "./cleanup";

export async function uploadFile(call: Call): Promise<Response> {
  if (call.body.length === 0) {
    throw new HttpError(400, "file is empty");
  }
  const id = randomToken(16);
  call.sql.exec("INSERT INTO files (id, created_at) VALUES (?, ?)", id, Date.now());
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
