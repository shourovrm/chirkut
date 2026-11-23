import { generateKeyPairSync } from "node:crypto";
import { cloudflareTest } from "@cloudflare/vitest-plugin";
import { defineConfig } from "vitest/config";

// A service account the Durable Objects see too: a held wake-up is sent from the
// WakeLimiter's alarm, which reads the secret from its own environment.
const { privateKey } = generateKeyPairSync("rsa", { modulusLength: 2048 });
const serviceAccount = JSON.stringify({
  client_email: "relay@demo.iam.gserviceaccount.com",
  project_id: "demo-project",
  private_key: privateKey.export({ type: "pkcs8", format: "pem" }),
});

export default defineConfig({
  plugins: [
    cloudflareTest({
      wrangler: { configPath: "./wrangler.jsonc" },
      miniflare: { bindings: { FCM_SERVICE_ACCOUNT: serviceAccount } },
    }),
  ],
});
