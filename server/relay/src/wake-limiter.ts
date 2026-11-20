import { DurableObject } from "cloudflare:workers";

const MIN_GAP_MS = 10_000;
const HOUR_MS = 3_600_000;
const MAX_PER_HOUR = 60;

export type WakeVerdict = { allowed: true } | { allowed: false; retryAfterSeconds: number };

// One object per push address. A Durable Object answers one request at a time,
// so two simultaneous wake-ups cannot both slip under the limit.
export class WakeLimiter extends DurableObject {
  constructor(ctx: DurableObjectState, env: Cloudflare.Env) {
    super(ctx, env);
    ctx.storage.sql.exec("CREATE TABLE IF NOT EXISTS wakes (at INTEGER NOT NULL)");
  }

  async tryWake(): Promise<WakeVerdict> {
    const sql = this.ctx.storage.sql;
    const now = Date.now();
    sql.exec("DELETE FROM wakes WHERE at <= ?", now - HOUR_MS);
    const { count, first, last } = sql
      .exec<{ count: number; first: number | null; last: number | null }>(
        "SELECT COUNT(*) AS count, MIN(at) AS first, MAX(at) AS last FROM wakes",
      )
      .one();

    if (last !== null && now - last < MIN_GAP_MS) {
      return { allowed: false, retryAfterSeconds: Math.ceil((last + MIN_GAP_MS - now) / 1000) };
    }
    if (count >= MAX_PER_HOUR && first !== null) {
      return { allowed: false, retryAfterSeconds: Math.ceil((first + HOUR_MS - now) / 1000) };
    }

    sql.exec("INSERT INTO wakes (at) VALUES (?)", now);
    // Idle addresses leave nothing behind once their last wake-up is an hour old.
    await this.ctx.storage.setAlarm(now + HOUR_MS);
    return { allowed: true };
  }

  async alarm(): Promise<void> {
    await this.ctx.storage.deleteAll();
  }
}
