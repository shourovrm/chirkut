# Community server

The community server is one Cloudflare Worker with one Durable Object per
community. A Durable Object is a small stateful unit with its own SQLite
database; all requests for one community reach the same object, so its data
needs no locks. One deployed Worker can hold many communities.

The server stores and forwards bytes it cannot read. It never receives a
private key, a message in plain form or the name of a sender.

## Addresses

Every path starts with `/c/{community}`, where `{community}` is a random
id made when the community is created. Bodies are JSON unless noted; byte
values inside JSON are base64url without padding.

## Who is asking

A member is an Ed25519 public key. A request that must come from a member
carries the header

    Authorization: Chirkut {memberKey}.{unixSeconds}.{signature}

The signature covers `{method}\n{path}\n{unixSeconds}\n{sha256 of the body}`.
The server rejects a time more than 60 seconds from its own clock.

A request that leaves something for a member carries no Authorization. It
carries `Delivery-Token: {token}`. The token is 32 random bytes that the
member chose and gave to their contacts. The server stores only its SHA-256.
This is sealed sending: the server learns who a message is for, not who
sent it.

## Requests

| Request | Who | Does |
|---|---|---|
| `POST /setup` | holder of the one-time setup code | creates a community and its first admin; returns the community id |
| `GET /` | anyone | a public page that says the server is ready or set up and points to `/owner`; it never shows a setup code |
| `GET /owner` | anyone | the owner sign-in page, or the list of communities when signed in |
| `POST /owner/sign-in` | holder of the owner code | checks the owner code and sets the session cookie |
| `POST /owner/new-community` | owner | makes a one-time setup link and QR code for a new community |
| `POST /owner/setup-code` | holder of the owner code (`Authorization: Bearer`) | returns a one-time setup code `{code}`; wrong codes share the owner sign-in limit |
| `GET /owner/communities` | holder of the owner code (`Authorization: Bearer`) | the communities of this home: id, name, number of members, whether it is a backup copy, when it ends if a deletion is planned, and the admin who waits for a yes to a backup |
| `POST /owner/communities/{id}/delete` | holder of the owner code | deletes a community, or plans it: see Deleting a community |
| `POST /owner/communities/{id}/keep` | holder of the owner code | cancels a planned deletion |
| `POST /owner/communities/{id}/backup` | holder of the owner code | answers the admin who asked for a backup, `{approve}` |
| `POST /owner/recover` | owner | makes a one-time link that lets a new phone join a community as an approved admin; takes only the community id, and a body with `key` is refused |
| `POST /owner/reset` | owner | deletes a community after its name is typed, by the same rule as the app |
| `POST /owner/sign-out` | owner | clears the session cookie |
| `GET /c/{c}` | anyone | name of the community and whether an invite is needed; a browser that opens an invite link or a contact code gets a page with Open in Chirkut |
| `POST /c/{c}/invites` | admin | makes an invite code for an hour, a day (the default) or a week, and for 1 person (the default) or 50; the old one stops working |
| `POST /c/{c}/join` | anyone with the invite code | asks to join with a member key and an encrypted profile; the owner's recovery code makes an admin at once |
| `PUT /c/{c}/name` | founder | renames the community, here and on the owner page; any admin while there are no signed records |
| `GET /c/{c}/members` | member | the community's name, the members with role and encrypted profile, and `deletion: {at, by?}` while one is planned; admins also see people waiting, and `copyAskedBy` while a backup waits for the owner |
| `POST /c/{c}/members/{key}/approve` | admin | lets a waiting person in |
| `POST /c/{c}/members/{key}/remove` | admin, or the member themselves | removes a member |
| `POST /c/{c}/members/{key}/role` | admin | makes a member an admin or an ordinary member |
| `PUT /c/{c}/me` | member | sets the member's encrypted profile, delivery token hash and push address |
| `POST /c/{c}/key-packages` | member | uploads one-use MLS key packages (`keyPackages`, at most 100 stored) and/or one last-resort package (`lastResort`, replaces the old one) |
| `POST /c/{c}/members/{key}/key-package` | member, or holder of that member's delivery token | takes one key package and deletes it; when none is left, returns the last-resort package without deleting it; at most 10 takes an hour per taker and member (429) |
| `POST /c/{c}/mailboxes/{key}` | holder of the delivery token | leaves one sealed message, at most 256 KB |
| `GET /c/{c}/mailbox` | member | the messages waiting, oldest first |
| `POST /c/{c}/mailbox/ack` | member | deletes the messages named |
| `GET /c/{c}/live` | member | a WebSocket on which new messages arrive at once |
| `POST /c/{c}/files` | member | stores one encrypted file, at most 30 MB; returns its id |
| `GET /c/{c}/files/{id}` | anyone who knows the id | returns the encrypted file |
| `GET /c/{c}/turn` | member | short-lived addresses and passwords for the call relay |

## Signed admin records

Every admin decision is a record signed by the deciding member's key (Ed25519):
`{seq, action, subject, signer, data, signature}`. The action is `approve`,
`remove`, `make-admin`, `remove-admin`, `bootstrap` or `add-backup`. The
signed text is
`chirkut-admin-record\n{community}\n{seq}\n{action}\n{subject}\n{signer}\n{data}`
with keys in base64url; `{community}` is the id members know, which a backup
keeps as its origin id.

- `POST /c/{c}/members/{key}/approve|remove|role` take an optional `record`.
  The server checks that the signer is the requester, the signature, that the
  action and subject match the route, and that `seq` is the next one (409
  otherwise), then stores it with the change.
- The founder is the signer of record 0. Only the founder may remove or demote
  the founder (403 for anyone else).
- `GET /c/{c}/members` adds `records`, in order.
- `POST /c/{c}/records` (admin) takes a first record: `make-admin` of oneself
  when there is one admin and no records; `bootstrap` (data
  `adminKeys|memberKeys`, once) when there are several admins; or
  `add-backup` (data: the approved backup address, once).

The server only checks the form. Phones replay the records from the founder,
whose key they pin when they first see it, stop at the first record that does
not hold, and trust nothing the records do not support: a listed member the
records do not support is shown as not confirmed, and is never an admin. A
community with no records and no pinned founder is trusted as before.

## Backup home

Admins can keep a copy of a community on a second server, once the community
has two admins. Servers never talk to each other: admin phones copy every
decision to both, and each member's phone updates its own record on both.

| Route | Who | What |
|---|---|---|
| `POST /c/{c}/backup-requests` | admin | asks for a backup at `{address}`; 202. The owner approves or declines on the owner page |
| `GET /c/{c}/backup` | member | `{status: none\|waiting\|approved, address?}` |
| `POST /c/{c}/mirror` | admin, at most 1 MiB | on the backup: members with role and sealed profile, records, and the open invite. Records must extend those held, the sender must stay an admin, members not listed are removed |

The backup address reaches phones only in a signed `add-backup` record. A phone
moves to the backup at once when the main server's records do not verify or
come back fewer than before, or when it says the community was deleted (410);
after an hour in which the member list answered 404; and after 3 days in which
the server did not answer. Messages still waiting on the old server are lost;
chats on phones are kept.

After a move the backup is the main home, and its admins can name a new backup.
A newer `add-backup` record replaces the one before it.

## Deleting a community

Whoever holds the owner code of a home can delete a community in it. The home and
its other communities stay.

- With one member or none, or when the records name a backup on another home, the
  community is deleted at once.
- Otherwise it is planned for 7 days later. Every member's phone shows the date and
  who asked for it, and the owner can cancel. During that time one admin is enough
  to ask for a backup, and the server approves it by itself, so an admin can keep
  the community against the owner's wish. The owner can still name an admin.

When the time comes the object's alarm deletes everything but a mark, and the
community answers 410 from then on. Phones with a backup move to it. Phones without
one keep the chats for reading and say that the community was deleted.

An owner can always delete the Worker itself at Cloudflare, with no notice. Only a
backup made before protects against that.

## Guest passes

A member lends a mailbox to a person in no community, for 1, 7 or 30 days.
Only the hash of a pass is stored, and a member has at most 20 open passes.

| Route | Who | What |
|---|---|---|
| `POST /c/{c}/guests` | member | makes a pass `{days}`; returns `{pass, expiresAt}` |
| `GET /c/{c}/guests` | member | the member's passes: the guest's key once taken, and the end date |
| `POST /c/{c}/guests/{key}/end` | member | deletes the pass and the guest's mailbox |
| `POST /c/{c}/guests/redeem` | anyone with the pass | binds the guest's key and delivery token hash; 409 for a second key |
| `GET /c/{c}/guest/mailbox`, `POST /c/{c}/guest/mailbox/ack` | guest, signed | the guest's own mailbox |
| `POST /c/{c}/guest/messages`, `POST /c/{c}/guest/key-package` | guest, signed | writes to, or takes a key package of, the pass's member only |

A guest has no member role, so every member route refuses it. A guest's
delivery token works on its mailbox while the pass lives. Expired passes and
their messages are deleted by the cleanup, and a removed member's passes go
with it. Guests get no push wake-ups, files or calls.

## The owner

The owner is whoever controls the Cloudflare account. The owner code is a
Worker secret, `OWNER_CODE`, set with `wrangler secret put OWNER_CODE`. Without
it the `/owner` pages only say how to set it. The pages are plain HTML forms;
every change is a POST. Signing in compares the code in constant time, allows 5
wrong codes per address in 15 minutes, and sets an HttpOnly, Secure,
SameSite=Strict cookie that holds an expiry time and its HMAC, valid for one hour.

The Setup object keeps the list of communities made through `POST /setup`
(name and creation date), so communities made before the list existed are not
shown. The member, admin and waiting counts come from each community.

A recovery link has the form of an invite link, `https://{server}/c/{c}#invite={code}&key={secret}`.
The code works once and replaces any earlier recovery code. The community secret
in `key` is never known to the server: the owner pastes an invite link an admin
shared earlier, and the owner page splits it in the browser, sends only the
community id, and builds the recovery link there.

The phone that installed the server keeps its address and owner code in the
encrypted database, after the owner confirms they saved the code themselves. It
uses them, after the screen lock, to get a setup code for each further community
on the same server. Another phone can be given the address and owner code once.

A server is updated only when a person asks for it, in the settings of a community they
founded. The app takes a new Cloudflare code, checks that the account holds this
server, and replaces the program with the one it ships
(`PUT .../scripts/<name>/content`), where the name is the first part of the server's
address. Bindings, secrets and the stored data stay. A server without a call relay key
gets one. A server that needs a new binding or migration cannot be updated this way.

## Rules

- A message for a group is left in each member's mailbox by the sender's
  phone. The server holds no list of groups.
- Call setup travels as ordinary sealed messages. The server has no call
  request of its own.
- A message that is not collected is deleted after 30 days, a file after 30
  days, a used key package at once, an invite when its last use is taken. An
  invite is refused once its time has passed. A group invite saves the admin
  from making 50 links; an admin still approves each person.
- The invite page builds the link into the app in the browser, so the invite
  code and the community secret after `#` are not sent to the server.
- The sender says whether a message wakes the member (`wake`) and whether it is
  urgent (`urgent`), such as a new call. The server asks the push relay to wake
  the member's push address unless the member is listening. A member listens
  when a WebSocket of theirs was opened or sent `ping` in the last 25 seconds. An
  urgent message always wakes. The request holds the push address, `urgent`
  when it is, and nothing else.
- Each mailbox accepts at most 120 messages a minute. A mailbox holds at most
  1000 messages and a community 20,000 in all (429). The sender of a message is
  sealed, so the limit is on what a message is aimed at: a flood fills only the
  mailbox it targets.
- A member may store 500 MB of files and a community 4 GB (413).
- The push relay answers 429 with `Retry-After` for more than 60 requests an
  hour per push address or 120 a minute per IP. Its `POST` and `GET /reports`
  answer 404 when `REPORTS_ENABLED` is `"false"`, which a public relay sets.
- A person in another community reaches a member the same way: with that
  member's key, the server's address and the delivery token, all three of
  which are in a contact code.

## Setup from the app

While `CLOUDFLARE_CLIENT_ID` is empty, the setup opens Cloudflare's page for making an
API token, with the permissions filled in (`community/CloudflareCode.kt`). Before that,
a page of its own helps a person without an account to sign up and confirm the email,
because Cloudflare refuses the steps below until the email is confirmed
(`Problem.EmailNotConfirmed`). The person makes the token, copies it and pastes it in the app, which calls it a
"Cloudflare code". The app then does the steps below, except that it cannot give
a pasted token back: it does not store it, and asks the person to delete it. While it
works, the app shows how far it is (`SetupStage`). After a failure, Try again uses the
same code.

With a client id, it opens Cloudflare's sign-in in the browser (OAuth with PKCE, no client
secret). Cloudflare returns to `chirkut://cloudflare` with a one-time code, which
the app trades for an access token. With it the app:

1. finds the one account the person chose;
2. gives the account a `workers.dev` name if it has none;
3. uploads `app/src/main/assets/server/` as `chirkut-server`. When a server of that name
   has a community already, the new one becomes `chirkut-server-2`, and so on;
4. turns its address on and waits for `GET /` to say the server is ready;
5. sets a fresh `OWNER_CODE`, which the app shows once and keeps encrypted;
6. makes a key for Cloudflare's call relay (a TURN key) and sets `TURN_KEY_ID`
   and `TURN_KEY_API_TOKEN`, so calls connect on strict networks too;
7. reads the setup code from `POST /owner/setup-code`;
8. gives the token back. It is never stored.

A server that already has a community is never changed. The phone keeps the address and
owner code of each server the person owns. Servers in one account share its free limits.

A call relay key needs Realtime to be activated in the Cloudflare account, which may ask
for a payment card. Only the person can do that. When Cloudflare gives no key, the server
is set up without one, and a page after the setup opens Realtime at Cloudflare. Once the
person has turned it on, the app asks for the key again with the same code. The person can
skip that page; Update home in Settings tries again later.

`npm run build` in `server/` refreshes the copy of the program the app ships.
Run it after every change to the server.

To register the app with Cloudflare, once for the project: in the dashboard
open Manage Account, OAuth clients, and create a client with grant type
authorization code, token authentication `none`, redirect address
`chirkut://cloudflare`, and the scopes in `community/CloudflareSignIn.kt`. Put its
client id in `CLOUDFLARE_CLIENT_ID` in that file. A new client works only for
members of its own account; to open it to everyone, verify a domain and make it
public.

## Push relay

The relay is a second, separate Worker run by the project. It holds the
app's Google push key. `POST /wake` with a push address makes it send one
empty, high-priority signal through Google's push service. It limits how
often one address can be woken: every 10 seconds, or every second when the
wake-up is urgent. In test builds it also accepts the temporary
quality reports on `POST /reports`.
