// Secrets are not in wrangler.jsonc, so `wrangler types` cannot know them.
// They are optional: a missing one is answered with a 503, not a crash.
declare namespace Cloudflare {
  interface Env {
    FCM_SERVICE_ACCOUNT?: string;
    REPORTS_READ_TOKEN?: string;
    // "false" switches test reports off; see reports.ts.
    REPORTS_ENABLED?: string;
  }
}
