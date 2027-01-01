# Messaging in the app

How the app's parts talk to the community server (docs/server.md) and to each
other. Code names are in `app.chirkut`.

## Parts

| Part | Does |
|---|---|
| `encryption.Identity` | the member's Ed25519 key pair; signs requests |
| `encryption.GroupEncryption` | one encrypted chat; the only code that touches the MLS library |
| `community.ServerApi` | the server's requests as Kotlin functions |
| `messaging.Messenger` | starts chats, sends, and collects the mailbox |
| `messaging.MessagingStore` | what the Messenger needs stored, kept in the encrypted database |
| `community.Session` | this member, the server and the Messenger of one community |
| `community.Communities` | every community of this phone, and the one that is shown |

## Several communities

A phone can be in several communities. Each has its own member key, its own
database file and its own connection to its server, so nothing of one community
ends up in another. Their servers get the same push address, so two servers
that compare notes can tell it is the same phone. The wake-up names no
community, so every mailbox is collected. The Chats, Calls and People tabs list
all of them or the one chosen at the top (`community.CommunityChoice`). The
screens that open from the tabs are about the one that is shown.

## People in other communities

A contact code is
`https://{server}/c/{community}#contact={name}&key={member key}&token={delivery token}`.
A browser shows a page that opens it in the app; the part after `#` never
reaches a server. Whoever holds the code can write to that person.

The phone that opens a code keeps the person as an outside contact. It takes
their key package from their server and leaves messages there, with the
delivery token and without saying who it is. Right after the chat starts it
sends a `contact` content with its own code, so the other phone can answer. The
receiver keeps that code only when its key is the key that signed the message.
When the code is of a community this phone is in, the ordinary chat there is used.

The two people's phones now contact each other's servers, so each server sees
the internet address of the other person's phone. An outside contact is not a
member: they are in no announcement and see no profile. Remove contact keeps
their row and drops everything they send from then on, until their code is
opened again.

## Joining

An invite link is `https://{server}/c/{community}#invite={code}&key={secret}`.
The part after `#` never reaches a server. `secret` is the community secret:
32 random bytes made by the person who started the community, base64url.

A phone that joins makes an Identity, a delivery token (32 random bytes) and
a profile, then calls `join`. Once an admin approves, it calls
`updateOwnRecord` with the SHA-256 of the delivery token and
`Messenger.publishKeyPackages(20)`. It publishes more when fewer than 5
remain.

## Profiles

A profile is the JSON `{"key", "name", "about", "deliveryToken"}`, with the
member's public key and the token as base64url. A profile whose key is not the
one the server lists it under is refused, so neither the server nor a member can
show one member's profile under another key. It is sealed with AES-256-GCM under the community secret, using the
platform's `javax.crypto`: 12 random bytes of nonce, then the ciphertext.
Every member can open every profile and so learns each member's delivery
token. The server cannot. A removed member still knows the secret; changing
it is not built yet.

## Messages

`Messenger.startChat(chatId, memberKeys)` makes a chat for two people or
many; `chatId` is 16 random bytes as hex. `send(chatId, content)` encrypts
once and leaves a copy in each member's mailbox. `collect()` fetches the
mailbox and stores what it can read. An item cannot be decrypted twice, so it
is stored together with the new state of its chat, in an inbox. It leaves the
inbox once it has been handled, and so survives a lost connection and the app
being stopped.

Two phones can start a chat with each other at the same moment. Each phone then
shows the messages of both chats in the one used last, when both have the same
disappear time. The other chat keeps its encrypted state for late messages.

There is one `Messenger` for each community. Two for the same one would change
the state of the same chats at once. No lock on that state is held during a request.

On screen, and through a whole call, the app listens on `/live` and collects
when a message arrives, and every 5 seconds in any case. A wake-up collects
once. While a call rings off screen, a foreground service keeps the app
running. The age of a call is counted in the server's time.

## Content

The content of a message is JSON, read and written with `org.json`. Every
content has `"id"` (16 random bytes as hex), `"at"` (the sender's clock in
milliseconds) and `"kind"`:

| kind | fields |
|---|---|
| `text` | `text`, optional `replyTo` (an id) |
| `photo`, `file`, `voice`, `video` | `fileId`, `fileKey`, `name`, `size`, `mime`; `caption` for a photo; `seconds` and `bars` for a voice note; `seconds` for a video |
| `poll` | `question`, `options` |
| `vote` | `poll` (an id), `option` (an index) |
| `read` | `upTo` (an id): the reader has seen the chat up to this message |
| `received` | `upTo` (an id): the phone has received the chat up to this message |
| `delete` | `targets` (ids): the sender's messages to remove where they have not been shown |
| `reaction` | `target` (an id), `emoji`: 👍 or ❤️, or empty to take the reaction back. The newest of each member counts |
| `skin` | `skin`: the id of the chat's skin. Any member may set it. In the announcements chat only an admin may, and it is the skin of the whole community |
| `notice` | `title`, `details`, optional `event` or `poll`, optional `photos`: a list of files, each with the file fields above. An older version shows the notice without them |
| `contact` | `code`: the sender's own contact code, for a person in another community |
| `leave` | `remover`: the hex key of the member who takes the sender out of this group |
| `call` | `call` (an id), `step` (offer, ringing, answer, candidate, hangup, decline, members, microphone), `data`; optional `with` and `starter` on an offer |

A content of kind `call` is handed to the call engine and not stored. The phone
that is called sends `ringing` when it starts to ring.

A member cannot take their own key out of a group. They send `leave` and forget the
group on their phone. The member they name in `remover` takes them out, so that two phones
never do it at once. It is the one whose phone got their latest message, as that phone is
the most likely to be on. Until it is, the others still list them. An older version stores
it as an unknown message and removes nobody.

People added to a chat later get its name and its skin again, because they
cannot read what was sent before.

A call with several people is a set of one-to-one connections that share one
call id. Each step travels in the one-to-one chat of the two people it
connects. An offer may carry `with`: the hex keys of the others already in
the call, which the ringing screen names. It may also carry `starter`: the hex
key of whoever started the call. Without it, the sender started the call.
Only the starter can end the call for everyone, with a `hangup` whose
`data` is `everyone`. Each phone that gets it leaves and sends its own
`hangup` to the others. From anyone else, and on an older version, it is a
plain `hangup`. Once a connection is up, each phone
sends a `members` step to everyone it is connected with; its `data` is a
JSON array of their hex keys. A phone that learns of someone it has not met
connects to them if its own key is the lower of the two, and the other phone
answers that offer without ringing, because the call id is the one it is in.
A phone sends a `microphone` step with the `data` `muted` or `on` when its
microphone is turned off or on, and to whoever connects while it is off. An
older version leaves the step out.

A phone that hangs up leaves the call at once and sends its `hangup` afterwards,
which can take a minute on a bad connection. Until the other phone gets it, that
phone may offer again to reconnect. An offer in a call with one person that has
ended here is ignored, so it does not ring.

## Files

A file is sealed with AES-256-GCM under a fresh random 32-byte key before
`uploadFile`. The key travels in the message as `fileKey`. The message also
says where the file is, as `server` and `community`; without them it is in
the community of the chat. A phone fetches a file from another server only when
an outside contact lives there.

## What the server can still see

The chat id of each sealed message is readable by the server, as the group id
inside the MLS bytes would be. So the server can tell which mailboxes belong
to one chat. It cannot tell who sent a message or read it.
