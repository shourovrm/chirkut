// Secrets are not in wrangler.jsonc, so `wrangler types` cannot see them.
interface Env {
  // The call relay's key: its id and its token. Without both, calls get STUN only.
  TURN_KEY_ID?: string;
  TURN_KEY_API_TOKEN?: string;
  // Opens /owner. Set with `wrangler secret put OWNER_CODE`; never in code or wrangler.jsonc.
  OWNER_CODE?: string;
}
