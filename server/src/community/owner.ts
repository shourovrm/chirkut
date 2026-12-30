import { randomToken, sha256, toBase64Url } from "../lib/bytes";
import { createTables } from "./schema";

export const RECOVERY_HASH = "recovery_hash";

export interface CommunitySummary {
  members: number;
  admins: number;
  waiting: number;
}

function count(sql: SqlStorage, where: string): number {
  return sql.exec<{ total: number }>(`SELECT count(*) AS total FROM members WHERE ${where}`).one().total;
}

export function summarize(sql: SqlStorage): CommunitySummary {
  return {
    members: count(sql, "role IN ('member', 'admin')"),
    admins: count(sql, "role = 'admin'"),
    waiting: count(sql, "role = 'pending'"),
  };
}

// One recovery code at a time: a new one replaces the old. Whoever joins with it becomes an
// admin at once, so only the owner's page hands it out.
export async function issueRecovery(sql: SqlStorage): Promise<string> {
  const code = randomToken(16);
  const hash = toBase64Url(await sha256(new TextEncoder().encode(code)));
  sql.exec("INSERT OR REPLACE INTO meta (name, value) VALUES (?, ?)", RECOVERY_HASH, hash);
  return code;
}

export const DELETED_MARK = "deleted";

// Deletes everything the community holds and closes its open connections. Only a mark is left,
// so that phones can tell a deleted community from one that never existed.
export async function wipe(state: DurableObjectState): Promise<void> {
  for (const socket of state.getWebSockets()) {
    socket.close(1000, "community removed");
  }
  await state.storage.deleteAlarm();
  await state.storage.deleteAll();
  createTables(state.storage.sql);
  state.storage.sql.exec("INSERT INTO meta (name, value) VALUES (?, '1')", DELETED_MARK);
}
