import { cloudflareTest } from "@cloudflare/vitest-plugin";
import { defineConfig } from "vitest/config";

export default defineConfig({
  // relay/ has its own configuration and runs its own tests.
  test: { include: ["test/**/*.test.ts"] },
  plugins: [
    cloudflareTest({
      wrangler: { configPath: "./wrangler.jsonc" },
      // Set so the tests can exercise the push relay and the TURN service
      // (both are mocked; nothing leaves the machine).
      miniflare: {
        bindings: {
          RELAY_URL: "https://relay.test",
          TURN_KEY_ID: "turn-key-id",
          TURN_KEY_API_TOKEN: "turn-token",
          OWNER_CODE: "owner-code-for-tests",
        },
      },
    }),
  ],
});
