// Secrets are not in wrangler.jsonc, so `wrangler types` cannot see them.
interface Env {
  TURN_KEY_API_TOKEN?: string;
}
