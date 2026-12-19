# Chirkut push relay

A small Cloudflare Worker run by the project, separate from the community server. It holds the app's Google push key, which a community server must never see.

- `POST /wake` with `{"pushAddress": "..."}` sends one empty, high-priority message through Firebase Cloud Messaging, which wakes the phone so it fetches its mailbox. The relay sees the push address and nothing else.
  - Each address can be woken once every 10 seconds (a wake-up that comes sooner is held and sent when the gap ends) and 60 requests an hour (answer 429 with `Retry-After`).
  - Each calling IP address (`CF-Connecting-IP`) can make 120 wake requests a minute, bad ones included (429 with `Retry-After`). The request body is at most 1 KB and the address at most 512 characters. There is no secret to check: the community server program ships inside the public app, so these limits are the defence.
  - 410 means Google no longer knows the address; the community server should forget it.
  - 503 means `FCM_SERVICE_ACCOUNT` is not set.
- `POST /reports` (test builds only) accepts a JSON object of at most 8 KB. Only these keys are allowed: `duration`, `connectionKind`, `packetsLost`, `jitter`, `roundTripTime`, `reconnects`, `endReason`, `rating`, `problems`, `phoneModel`, `androidVersion`, `networkType`, `appVersion`. Values are numbers, booleans or text up to 200 characters. Reports are kept 30 days. One IP address can send 30 an hour (429). A relay for public builds sets `REPORTS_ENABLED` to `"false"` (`npx wrangler deploy --var REPORTS_ENABLED:false`); `POST` and `GET /reports` then answer 404. The relay in this repository leaves it unset, so it takes reports.
- `GET /reports` with `Authorization: Bearer <REPORTS_READ_TOKEN>` returns the reports as JSON, each with its arrival time.

Every error is `{"error": "..."}` with a matching status.

## One-time Firebase setup

1. In the Firebase console (https://console.firebase.google.com), create a project.
2. Add an Android app to it with the package name `app.chirkut`. Put the `google-services.json` it offers into the Android app when that is wired up.
3. Project settings, Service accounts, "Generate new private key". This downloads a JSON file. Keep it out of the repository.

## Deploy

Run these in `server/relay/`. Log in once with `npx wrangler login`.

```
npm install
npx wrangler secret put FCM_SERVICE_ACCOUNT < path/to/service-account-key.json
openssl rand -base64 32 | tee ~/.chirkut-reports-token | npx wrangler secret put REPORTS_READ_TOKEN
npx wrangler deploy
```

The token is saved to `~/.chirkut-reports-token` so you can read reports later:

```
curl -H "Authorization: Bearer $(cat ~/.chirkut-reports-token)" https://chirkut-push-relay.<your-subdomain>.workers.dev/reports
```

## Develop

```
npm install
npm run typecheck
npm test
```

Tests answer Google's endpoints with mocks; nothing leaves the machine.
