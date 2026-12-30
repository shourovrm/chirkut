import { CLEANUP_INTERVAL_MS, RETENTION_MS } from "../lib/limits";
import { dropEndedGuests } from "./guests";

// One alarm per object, shared with a planned deletion: it rings for whichever comes first.
export async function alarmBy(state: DurableObjectState, time: number): Promise<void> {
  const pending = await state.storage.getAlarm();
  if (pending === null || pending > time) {
    await state.storage.setAlarm(time);
  }
}

export async function scheduleCleanup(state: DurableObjectState): Promise<void> {
  await alarmBy(state, Date.now() + CLEANUP_INTERVAL_MS);
}

function holdsExpirable(sql: SqlStorage): boolean {
  const row = sql
    .exec<{ found: number }>("SELECT EXISTS (SELECT 1 FROM messages) OR EXISTS (SELECT 1 FROM files) OR EXISTS (SELECT 1 FROM guests) AS found")
    .one();
  return row.found === 1;
}

export async function runCleanup(state: DurableObjectState): Promise<void> {
  const sql = state.storage.sql;
  const now = Date.now();
  const cutoff = now - RETENTION_MS;
  sql.exec("DELETE FROM messages WHERE received_at < ?", cutoff);
  sql.exec("DELETE FROM file_chunks WHERE file_id IN (SELECT id FROM files WHERE created_at < ?)", cutoff);
  sql.exec("DELETE FROM files WHERE created_at < ?", cutoff);
  sql.exec("DELETE FROM file_owners WHERE file_id NOT IN (SELECT id FROM files)");
  sql.exec("DELETE FROM key_package_takes WHERE hour < ?", Math.floor(now / 3_600_000));
  dropEndedGuests(sql);
  sql.exec("DELETE FROM mailbox_rate WHERE minute < ?", Math.floor(now / 60_000) - 1);
  if (holdsExpirable(sql)) {
    await state.storage.setAlarm(now + CLEANUP_INTERVAL_MS);
  }
}
