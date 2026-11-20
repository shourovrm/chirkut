import { DurableObject } from "cloudflare:workers";
import { randomToken, sameSecret } from "../lib/bytes";

const CODE = "code";
const USED = "used";

// Holds the one-time setup code. One instance exists per server.
export class Setup extends DurableObject<Env> {
  // The code to show on the setup page, made on first use; null once spent.
  code(): string | null {
    const kv = this.ctx.storage.kv;
    if (kv.get(USED)) {
      return null;
    }
    const existing = kv.get<string>(CODE);
    if (existing) {
      return existing;
    }
    const code = randomToken(32);
    kv.put(CODE, code);
    return code;
  }

  // True once, for the right code; the code is spent at the same moment.
  async consume(attempt: string): Promise<boolean> {
    const kv = this.ctx.storage.kv;
    const code = this.code();
    if (code === null || !(await sameSecret(code, attempt))) {
      return false;
    }
    kv.put(USED, true);
    kv.delete(CODE);
    return true;
  }
}
