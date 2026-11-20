import { DurableObject } from "cloudflare:workers";
import { randomToken, sameSecret, sha256, toBase64Url } from "../lib/bytes";
import { OWNER_SETUP_CODE_MS, OWNER_SIGN_IN_FAILURES, OWNER_SIGN_IN_WINDOW_MS } from "../lib/limits";
import { sessionIsValid, signSession } from "../owner/session";

const CODE = "code";
const USED = "used";
const SESSION_SECRET = "session_secret";
const ISSUED = "issued:";
const COMMUNITY = "community:";
const FAILURES = "failures:";
const CREATED_DIGITS = 15;

export interface RegisteredCommunity {
  id: string;
  name: string;
  createdAt: number;
}

interface Failures {
  count: number;
  since: number;
}

export type SignIn = "ok" | "wrong" | "limited";

async function hashed(code: string): Promise<string> {
  return toBase64Url(await sha256(new TextEncoder().encode(code)));
}

// One instance exists per server. It holds the setup codes, the list of communities and what
// the owner's sign-in needs. It keeps the name Setup so no migration is needed.
export class Setup extends DurableObject<Env> {
  // The first-run code to show on the setup page, made on first use. Null once it is spent or
  // once any community exists: from then on the owner makes the setup links.
  code(): string | null {
    const kv = this.ctx.storage.kv;
    if (kv.get(USED) || this.communities().length > 0) {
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

  // A new one-time setup code for the owner. Only its hash is kept.
  async issueCode(): Promise<string> {
    const code = randomToken(32);
    this.ctx.storage.kv.put(ISSUED + (await hashed(code)), Date.now() + OWNER_SETUP_CODE_MS);
    return code;
  }

  // True once, for the right code; the code is spent at the same moment.
  async consume(attempt: string): Promise<boolean> {
    const issued = ISSUED + (await hashed(attempt));
    const kv = this.ctx.storage.kv;
    const expires = kv.get<number>(issued);
    if (expires !== undefined) {
      kv.delete(issued);
      return expires > Date.now();
    }
    const code = this.code();
    if (code === null || !(await sameSecret(code, attempt))) {
      return false;
    }
    kv.put(USED, true);
    kv.delete(CODE);
    return true;
  }

  // The key starts with the creation time, so the list comes back oldest first.
  register(id: string, name: string): void {
    const created = String(Date.now()).padStart(CREATED_DIGITS, "0");
    this.ctx.storage.kv.put(`${COMMUNITY}${created}:${id}`, name);
  }

  forget(id: string): void {
    for (const [key] of this.ctx.storage.kv.list({ prefix: COMMUNITY })) {
      if (key.endsWith(`:${id}`)) {
        this.ctx.storage.kv.delete(key);
      }
    }
  }

  communities(): RegisteredCommunity[] {
    const found: RegisteredCommunity[] = [];
    for (const [key, name] of this.ctx.storage.kv.list<string>({ prefix: COMMUNITY })) {
      const [created, id] = key.slice(COMMUNITY.length).split(":");
      found.push({ id, name, createdAt: Number(created) });
    }
    return found;
  }

  // Checks the owner code. After too many wrong codes from one address that address is
  // refused for a while, even with the right code.
  async signIn(address: string, attempt: string): Promise<SignIn> {
    const kv = this.ctx.storage.kv;
    const now = Date.now();
    const recorded = kv.get<Failures>(FAILURES + address);
    const failures = recorded && now - recorded.since < OWNER_SIGN_IN_WINDOW_MS ? recorded : { count: 0, since: now };
    if (failures.count >= OWNER_SIGN_IN_FAILURES) {
      return "limited";
    }
    const code = this.env.OWNER_CODE;
    if (code && (await sameSecret(code, attempt))) {
      kv.delete(FAILURES + address);
      return "ok";
    }
    kv.put(FAILURES + address, { count: failures.count + 1, since: failures.since });
    return "wrong";
  }

  async startSession(): Promise<string> {
    return signSession(this.sessionSecret(), Date.now());
  }

  async isSession(session: string): Promise<boolean> {
    return sessionIsValid(this.sessionSecret(), session, Date.now());
  }

  private sessionSecret(): Uint8Array<ArrayBuffer> {
    const kv = this.ctx.storage.kv;
    const existing = kv.get<Uint8Array<ArrayBuffer>>(SESSION_SECRET);
    if (existing) {
      return existing;
    }
    const secret = crypto.getRandomValues(new Uint8Array(32));
    kv.put(SESSION_SECRET, secret);
    return secret;
  }
}
