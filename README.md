# Chirkut (চিরকুট)

Chirkut is a messenger for local communities: chat, voice calls and video
calls on Android. A chirkut is a small handwritten note.

## Status

Chirkut is in early testing, at version 0.0.6. The Android app has
encrypted one-to-one and group chat, one-to-one and group voice and video
calls, forwarding, notifications with reply, several communities at once, and
contact codes for people in other communities. The community server in
`server/` is a Cloudflare Worker. Some screens still show sample data: the
invite and security code screens and the notice board.

## Design

These points are settled.

- Messages, files and call records are stored only on the phones.
- Each community runs its own small server, and the app is pointed at that
  server on first launch. No global service exists.
- The server handles only data it cannot read. It keeps the member
  directory, passes call-setup messages, holds encrypted messages for a
  phone that is offline, and triggers the push notification that wakes a
  phone.
- Chat is end-to-end encrypted with an existing, audited library. The
  project does not write its own cryptography.
- Calls use WebRTC, the standard voice and video stack. A call connects
  phone to phone when the networks allow it and goes through a relay
  (a TURN server) when they do not.
- A call with several people connects every phone directly to every other.
  Each phone sends its own copy of its voice and picture to each other
  person. The app sets no limit on how many people a call holds; the phones
  and the network do. The video upload allowance is shared between the people.
  Anyone in a call can add a member, and a call from a group chat rings its
  members.
- A user is a key pair generated on the phone, with no phone number.
  Two contacts confirm each other with a security code: they scan each
  other's QR code or compare a number. The number is computed from both
  keys, so both phones show the same one.
- Sending is sealed. A message carries its sender's identity only inside
  the encrypted part, and a phone sends without logging in, showing a token
  that proves membership of the chat. The server learns which chat or
  person a message is for, not who sent it. The server still sees the
  internet address a message came from, and in a small chat the timing can
  give the sender away.
- A contact code is a QR code or link holding a person's public key, their
  server's address and a delivery token. Two people in different
  communities exchange codes and then chat and call one to one.
- A server is set up inside the app, with a free Cloudflare account. The
  person signs in to Cloudflare in the browser and allows it; the app installs
  the server in their account, gives the access back, and makes that person
  the first admin. This works once the app is registered with Cloudflare
  (`docs/server.md`). Until then the person makes a code at Cloudflare and pastes
  it in the app, which installs the server with it.
  One server can hold many communities. It does not update itself; a
  community's founder updates it from the app with a new Cloudflare code. The
  server's owner, who holds the
  owner code, makes more communities, recovers a lost admin and resets a
  community on a web page of the server, without any phone.
- First launch offers Join a community, Start a community and Skip. A person with no
  community sees Join a community and Start a community on the home screen,
  each with a short guide, and both are in Settings too.
- A community has its own server. The person who starts it is its first
  admin, and any admin can make another member an admin.
- The community server is a Cloudflare Worker written in TypeScript, and
  Cloudflare's relay carries calls that cannot connect directly. A community
  needs no machine of its own.
- The MLS library is mls-kmp 1.3.0, reached only through one file of our
  own so it can be replaced. It is one month old and unaudited. It is
  accepted for testing with known communities and must be audited or
  replaced before a public release.
- A push relay run by the project holds the app's Google push key. A
  community server asks it to wake a phone; it sees a push address, the
  time and which server asked.
- Chat encryption uses MLS, the IETF standard for group encryption. It is
  an open standard, so the project does not depend on libsignal and its AGPL
  licence, and one-to-one and group chat share the same code.
- Google's push service wakes the phone with an empty signal. The phone then
  fetches its messages itself, so Google sees the time of a message and
  nothing else.
- The app is published on GitHub Releases as one APK per processor type.
  The Play Store is not the main channel. The app looks there for a newer
  version when it is opened, at most every 6 hours after a check that
  worked, and offers to download and install it. GitHub sees the phone's
  internet address, and nothing about the person or the community.
- The interface is in English by default, with Bangla as an option.

## Features

The build order is: identity and local storage, the community server,
one-to-one chat, attachments, one-to-one calls, group chat, group calls,
moving to a new phone.

- Announcements: a channel where only admins post.
- Admin roles: approve a member, remove a member, hand the role on.
- Voice notes.
- Low-data mode: audio-only calls and compressed photos.
- Disappearing messages, with a timer per chat.
- Several communities in one app.
- Polls and event notices.
- Sharing a message or attachment to another app through the Android share
  sheet.
- Previews in a chat: a photo, the first page of a PDF, and a card for a
  link with the page title, the site name and a thumbnail. The sender's
  phone makes the link card, so the receiver's phone
  contacts no website until the person opens the link.
- Opening: a tapped link shows its full address and asks before it opens
  in the phone's browser. A file can be opened with another app, saved or
  shared. The app has no browser of its own.
- Invites: an admin shows a QR code in person, or sends the invite link
  through any app with the Android share sheet.
- Test reports, temporary. While the app is being tuned, test builds
  record call and delivery quality and ask "How was the call?" after each
  call. With the tester's agreement the report goes to an address the
  developer runs. It holds no names, message content, keys, internet
  addresses or who called whom. Public builds do not send reports. The
  whole feature is removed once the quality is settled.
- Profiles: a photo, a name and an about line. Only members of the community
  see a profile, and the server stores it in a form it cannot read.

The look of the app is set in `docs/design-system.md`, its wording in
`docs/copy.md`, and the full list of settings in `docs/settings.md`.

## Open decisions

- Larger group calls. Calls bigger than direct connections allow need a media
  server, and the media must then be encrypted per frame on the phone so the
  server cannot decode it. The owner plans to add one later.
- Hosts for people who cannot set up a server. A server can hold many
  communities, so one host can serve others. Who the first hosts are is not
  decided. The project running one would make it a service operator.
- Name. No messenger named Chirkut was found on the Play Store in November
  2026. The trademark register has not been searched.

## Build

The build needs JDK 17 or newer, the Android SDK with platform 37, and
[just](https://github.com/casey/just). `ANDROID_HOME` points at the SDK, or
`local.properties` in the repository root holds `sdk.dir=/path/to/sdk`. The
Gradle wrapper (`./gradlew`) downloads Gradle itself.

    git clone https://github.com/shourovrm/chirkut.git
    cd chirkut

The build stops without `app/google-services.json`, the Firebase client file
that lets the phone receive push messages. The file is kept out of git, so each
copy of the project needs its own:

1. Create a project in the [Firebase console](https://console.firebase.google.com).
2. Add an Android app with the package name `app.chirkut`.
3. Download `google-services.json` and put it in `app/`.

A release build is signed only when `keystore.properties` exists in the
repository root. It holds four lines, and both files stay out of git:

    storeFile=../chirkut-release.jks
    storePassword=...
    keyAlias=...
    keyPassword=...

Without it the debug build is signed with Android's own debug key and the
release APKs are left unsigned. A phone refuses an update signed with a
different key than the installed app, so an APK built on a second computer
installs over the first one only when both use the same key file.

## Run

`just dev` installs the debug build on the connected phone or emulator.
`just build` produces the release build.

## Release

The app's updater reads the newest GitHub release. The tag, the version name
and the file names must match, and every file must be signed with the same key
as the installed app. For version 0.0.7:

1. Raise `versionCode` and set `versionName` to `0.0.7` in
   `app/build.gradle.kts`, then run `just check` and `just build`.
2. Copy the three APKs from `app/build/outputs/apk/release/` and name them
   `chirkut-0.0.7-arm64-v8a.apk`, `chirkut-0.0.7-armeabi-v7a.apk` and
   `chirkut-0.0.7-x86_64.apk`.
3. Install the one for your phone over the app and try it.
4. Publish a release with the tag `v0.0.7` and all three files. A draft or a
   pre-release is not offered.

## Test

`just check` runs lint, compilation and the unit tests.
