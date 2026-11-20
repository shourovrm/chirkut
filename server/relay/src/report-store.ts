import { DurableObject } from "cloudflare:workers";

const KEEP_MS = 30 * 24 * 3_600_000;

export interface StoredReport {
  receivedAt: number;
  report: unknown;
}

// A single object holds all reports: they are few, and temporary.
export class ReportStore extends DurableObject {
  constructor(ctx: DurableObjectState, env: Cloudflare.Env) {
    super(ctx, env);
    ctx.storage.sql.exec(
      "CREATE TABLE IF NOT EXISTS reports (id INTEGER PRIMARY KEY AUTOINCREMENT, received_at INTEGER NOT NULL, body TEXT NOT NULL)",
    );
  }

  add(report: unknown): void {
    const now = Date.now();
    this.ctx.storage.sql.exec("DELETE FROM reports WHERE received_at < ?", now - KEEP_MS);
    this.ctx.storage.sql.exec("INSERT INTO reports (received_at, body) VALUES (?, ?)", now, JSON.stringify(report));
  }

  list(): StoredReport[] {
    return this.ctx.storage.sql
      .exec<{ received_at: number; body: string }>("SELECT received_at, body FROM reports ORDER BY id")
      .toArray()
      .map((row) => ({ receivedAt: row.received_at, report: JSON.parse(row.body) }));
  }
}
