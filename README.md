# Chirkut (চিরকুট)

Chirkut is a messenger for local communities: chat, voice calls and video
calls on Android. A chirkut is a small handwritten note.

## Status

The repository holds a scaffold only. The app builds and shows a placeholder
screen. No messaging, calling or server code exists yet.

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
- A user is a key pair generated on the phone, with no phone number.
  Contacts verify each other by scanning a QR code.

## Open decisions

- Server platform. The leading candidate is a Cloudflare Worker in
  TypeScript, with Cloudflare's relay for calls. The alternative is a
  self-hosted server.
- Encryption library. The candidates are libsignal and MLS, the IETF
  standard for group encryption. This repository stays MIT-licensed, and
  libsignal is licensed AGPL-3.0, so choosing libsignal reopens the
  licence decision.
- Group calls. Direct connections work for about four to six people. Larger
  calls need a media server, and the media must then be encrypted per frame
  on the phone so the server cannot decode it.
- Push notifications. Google's push service rings reliably. A connection
  the app keeps open itself avoids Google and is often stopped by battery
  savers.
- Name. No messenger named Chirkut was found on the Play Store in November
  2026. The trademark register has not been searched.

## Install

The build needs JDK 17 or newer, the Android SDK with platform 37, and
[just](https://github.com/casey/just). `ANDROID_HOME` points at the SDK.

## Run

`just dev` installs the debug build on the connected phone or emulator.
`just build` produces the release build.

## Test

`just check` runs lint, compilation and the unit tests.
