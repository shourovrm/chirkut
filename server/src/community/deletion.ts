import { wake } from "./wake";
import { alarmBy } from "./cleanup";
import { summarize, wipe } from "./owner";
import { roleOf } from "./members";
import { ORIGIN_ID } from "./records";

// A deletion is planned a week ahead, so admins have time to keep a copy. The object needs its
// own id to leave the Setup list when the alarm fires, so it stores the id when planning.
const DELETES_AT = "deletes_at";
const DELETED_BY = "deleted_by";
const COMMUNITY_ID = "community_id";
const NOTICE_MS = 7 * 24 * 60 * 60 * 1000;

export interface Deletion {
  at: number;
  by?: string;
}

export interface DeletionRequest {
  id: string;
  // Where this server was reached, to tell its own address from a backup home's.
  origin: string;
  by?: string;
}

export type DeletionOutcome = { deletesAt: number } | { deleted: true };

function stored(sql: SqlStorage, name: string): string | undefined {
  return sql.exec<{ value: string }>("SELECT value FROM meta WHERE name = ?", name).toArray()[0]?.value;
}

function store(sql: SqlStorage, name: string, value: string): void {
  sql.exec("INSERT OR REPLACE INTO meta (name, value) VALUES (?, ?)", name, value);
}

export function plannedDeletion(sql: SqlStorage): Deletion | null {
  const at = stored(sql, DELETES_AT);
  return at === undefined ? null : { at: Number(at), by: stored(sql, DELETED_BY) };
}

export function keepCommunity(sql: SqlStorage): void {
  sql.exec("DELETE FROM meta WHERE name IN (?, ?)", DELETES_AT, DELETED_BY);
}

// Nobody loses anything when nobody else is in it, when the phones can move to a backup home,
// or when this is a copy the phones never moved to.
function losesNothing(sql: SqlStorage, request: DeletionRequest): boolean {
  if (summarize(sql).members <= 1) return true;
  const backup = sql
    .exec<{ data: string }>("SELECT data FROM admin_records WHERE action = 'add-backup' ORDER BY seq DESC LIMIT 1")
    .toArray()[0]?.data;
  if (backup === `${request.origin}/c/${request.id}`) return false;
  return backup !== undefined || stored(sql, ORIGIN_ID) !== undefined;
}

export async function deleteCommunity(state: DurableObjectState, env: Env): Promise<void> {
  // The list entry goes first: if that fails, the alarm tries again with everything still here.
  const id = stored(state.storage.sql, COMMUNITY_ID) as string;
  await env.SETUP.getByName("setup").forget(id);
  await wipe(state);
}

// Closed apps learn of the date from a quiet wake-up, within the relay's usual limits.
async function wakeMembers(sql: SqlStorage, env: Env): Promise<void> {
  const rows = sql
    .exec<{ push_address: string }>("SELECT push_address FROM members WHERE role != 'pending' AND push_address IS NOT NULL")
    .toArray();
  await Promise.all(rows.map((row) => wake(env, row.push_address, false)));
}

export async function requestDeletion(state: DurableObjectState, env: Env, request: DeletionRequest): Promise<DeletionOutcome> {
  const sql = state.storage.sql;
  store(sql, COMMUNITY_ID, request.id);
  if (losesNothing(sql, request)) {
    await deleteCommunity(state, env);
    return { deleted: true };
  }
  const planned = plannedDeletion(sql);
  if (planned !== null) return { deletesAt: planned.at };
  const deletesAt = Date.now() + NOTICE_MS;
  store(sql, DELETES_AT, String(deletesAt));
  const role = request.by === undefined ? null : roleOf(sql, request.by);
  if (role === "admin" || role === "member") {
    store(sql, DELETED_BY, request.by as string);
  }
  await alarmBy(state, deletesAt);
  await wakeMembers(sql, env);
  return { deletesAt };
}
