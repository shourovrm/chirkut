// Secrets are not in wrangler.jsonc, so `wrangler types` cannot see them.
interface Env {
  TURN_KEY_API_TOKEN?: string;
  // Opens /owner. Set with `wrangler secret put OWNER_CODE`; never in code or wrangler.jsonc.
  OWNER_CODE?: string;
}
