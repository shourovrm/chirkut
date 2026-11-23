import { DurableObject } from "cloudflare:workers";
import { wakePhone } from "./fcm";

const MIN_GAP_MS = 10_000;
// An address with no wake-up for this long leaves nothing behind.
const IDLE_MS = 3_600_000;

// "now": send the wake-up at once. "later": it is sent when the gap since the last one ends.
export type WakeVerdict = "now" | "later";

// One object per push address. A Durable Object answers one request at a time, so two
// simultaneous wake-ups cannot both slip through. A wake-up is never dropped: one that
// comes too soon after the last is held, and several held ones become one.
export class WakeLimiter extends DurableObject<Cloudflare.Env> {
  async tryWake(pushAddress: string): Promise<WakeVerdict> {
    const storage = this.ctx.storage;
    const now = Date.now();
    const last = (await storage.get<number>("last")) ?? 0;
    if (now - last >= MIN_GAP_MS) {
      await storage.put("last", now);
      await storage.setAlarm(now + IDLE_MS);
      return "now";
    }
    if ((await storage.get<string>("pending")) === undefined) {
      await storage.put("pending", pushAddress);
      await storage.setAlarm(last + MIN_GAP_MS);
    }
    return "later";
  }

  async alarm(): Promise<void> {
    const storage = this.ctx.storage;
    const pending = await storage.get<string>("pending");
    if (pending === undefined) {
      await storage.deleteAll();
      return;
    }
    const now = Date.now();
    await storage.delete("pending");
    await storage.put("last", now);
    await storage.setAlarm(now + IDLE_MS);
    try {
      await wakePhone(this.env.FCM_SERVICE_ACCOUNT, pending);
    } catch (error) {
      // Only the error name is logged: the message could carry the push address.
      console.error("a held wake-up failed", error instanceof Error ? error.name : typeof error);
    }
  }
}
