# Chirkut community server

One Cloudflare Worker that holds many communities. Each community is one
Durable Object (a small stateful unit with its own SQLite database), so all
requests for a community meet in one place and need no locks. The server
stores and forwards bytes it cannot read: no private key, no message in plain
form, no sender name. The contract, request by request, is
[docs/server.md](../docs/server.md).

A second, tiny Durable Object (`Setup`) holds the setup codes, the list of communities and the owner's sign-in state. The owner manages communities on the Worker's `/owner` pages.

## Layout

    src/index.ts            Worker entry: setup page, POST /setup, hands /c/{id}/... to the community
    src/setup/              setup codes and community list, setup page, inline QR code encoder
    src/owner/              the owner pages: sign-in, session, new community, recover admin, reset
    src/community/          the community Durable Object: route table, one file per concept
    src/lib/                bytes, JSON and HTTP helpers, input validation, limits
    test/                   tests that run inside the Workers runtime (@cloudflare/vitest-plugin)

## Run locally

    npm install
    npm run dev          # http://localhost:8787, state kept under .wrangler/
    npm test             # tests in the Workers runtime
    npm run typecheck

Open http://localhost:8787 to see the ready page. It shows no code: set `OWNER_CODE`
(for local runs in `.dev.vars`), open `/owner` and choose New community to get the
one-time setup link and QR code; `POST /setup` spends it.

`npm run types` regenerates `worker-configuration.d.ts` after
`wrangler.jsonc` changes.

## Deploy

    npm install
    npx wrangler login
    npm run deploy

Wrangler prints the server's address (`https://chirkut-server.<account>.workers.dev`).
Open it in a browser: the page shows the setup link and QR code. Use them
from the Chirkut app to create the community. The code works once; after
that the page only says the server is set up.

### Optional settings

| Setting | Where | Effect |
|---|---|---|
| `RELAY_URL` | `vars` in `wrangler.jsonc` | address of the push relay Worker; empty means no wake-up calls |
| `TURN_KEY_ID` | secret: `npx wrangler secret put TURN_KEY_ID` | id of a Cloudflare Realtime TURN key (dashboard, Realtime, TURN); setup from the app sets it |
| `TURN_KEY_API_TOKEN` | secret: `npx wrangler secret put TURN_KEY_API_TOKEN` | the TURN key's API token; setup from the app sets it |
| `OWNER_CODE` | secret: `npx wrangler secret put OWNER_CODE` | opens `/owner`; keep it in a password manager, never in the repository |

With either TURN value missing, `GET /c/{c}/turn` answers with a STUN-only
list, which works for calls between phones that can reach each other directly.

## The owner pages

Set `OWNER_CODE`, then open `https://<your server>/owner` and sign in. There you can:

- see each community with its members, admins, people waiting and creation date;
- make a new community: a one-time setup link and QR code, valid for a day;
- recover an admin: a one-time link that lets a new phone join a community as an
  approved admin, keeping all members. Paste an old invite link of that community
  into the form: its `key=` part is the community secret, which only phones know.
  The page splits the link in your browser, so only the community reaches the server;
  the key stays after the `#` of the page address and in the link the page then builds
  (that page has no QR code, because the server cannot draw a link it never sees whole);
- reset a community: deletes all its data after you type its name.

The page at `/` is public and never shows a setup code: it says the server is ready, or set up,
and points to `/owner`. Setup codes only go to the owner, in two ways:

- on the `/owner` page, with **New community**. Do this for the first community too:
  set `OWNER_CODE`, sign in, then open the link or scan the QR code on the phone;
- from the app, which holds the owner code: `POST /owner/setup-code` with the header
  `Authorization: Bearer <OWNER_CODE>` answers `{"code": "..."}`, a one-time code that
  `POST /setup` spends. Wrong codes count against the same limit as the owner sign-in.

## Things to know

- A request is signed with the member's Ed25519 key; the signed text is
  `{method}\n{path}\n{unixSeconds}\n{sha256 of the body, base64url}`. The time may
  differ from the server clock by 60 seconds. A captured request can be
  replayed inside that window, so run the server only over HTTPS (workers.dev
  and custom domains are).
- A message or file is deleted 30 days after it arrived. The clean-up alarm
  runs once a day while a community holds any, so deletion can be up to a day late.
- Request logs hold addresses (community id, member public keys) but no bodies.
