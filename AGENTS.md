# Chirkut

A messenger for local communities (chat, voice, video) on Android, with a small server each community runs itself.

## Stack
android; profile copied from `~/.claude/stacks/android` (configs in repo root; do not edit)
House style: Kotlin, Compose only, no XML layouts; coroutines, no RxJava

## Commands (always use these, not raw tools)
- `just check`              lint + types + dead code + tests; once before commit
- `just slice-check <arg>`  the fastest check for one slice; what a worker runs
- `just build`              production build
- `just dev`                local run

## Layout (where things go)
app/     the Android app (package `app.chirkut`)
gradle/  version catalog (`libs.versions.toml`) and the Gradle wrapper
hooks/   the hook that protects lint configs and the justfile
A new file goes in the directory whose role matches; a new directory is asked for.

## Project facts
- README.md holds the settled design and the open decisions. Read it before proposing architecture.
- The app has the theme, the launcher icon, the splash screen, a first screen that asks for the name and photo and saves them to the encrypted database, and the Chats, Calls and People tabs. With no community, Chats shows the two ways to start one, and Calls and People are empty. Some screens still show sample data where no community stands behind them: the sample conversation and the notice board. The security code is computed from the two members' keys.
- `docs/design-system.md` and `docs/copy.md` set the look and the wording. `DesignGateTest` and `CopyTest` enforce them in `just check`.
- The community server has no directory yet. It gets one, with its own stack profile, once the server platform is decided.
- Boundaries: the server never receives plaintext messages, keys or media. No hand-written cryptography. Shared by several slices, so edited only in the main session: `docs/server.md`.
- `app/src/main/assets/server/index.js` is the built server the app installs. Run `npm run build` in `server/` after every server change, and commit the result.
- There is one `Messenger` per community and run of the app (`CommunityActivator.resume`). A second one for the same community would change the state of the same chats at once and make later messages unreadable.
- A closed app hears of news in three ways: the push signal (`PushService`), a check about every 15 minutes (`MailboxCheck`), and, when the person turns on Stay connected and battery use is unrestricted, a quiet line of its own (`StandbyConnection`, kept alive by `StandbyService`). `ChirkutApplication` decides which connection runs.
- Each community has its own database file: `chirkut.db` for the first, which also holds the profile and the settings, and `community-<n>.db` for the others. `community/Communities.kt` keeps them and the one that is shown. A file is never given to another community.
- Dependencies: Compose (UI toolkit of the chosen stack); detekt and ktlint (required by the android profile); JUnit 4, test only, added 2026-11-20 because the Gradle test task needs a test framework to run the gate tests; Navigation Compose, added 2026-11-20 to move between screens with a back stack; Room with KSP, and SQLCipher for Android, added 2026-11-20 for the encrypted database on the phone; Firebase Messaging and the google-services plugin, added 2026-11-20 to wake the phone through the push relay. Media3 Transformer, added 2026-11-20 to shrink videos before sending. CameraX video (`camera-video`), added 2026-11-24 for the video mode of the in-app camera.
- Every change to a database table raises the version in `storage/ChirkutDatabase.kt` and comes with its upgrade step (a Room Migration). The database is never wiped on an update. Room writes each version's layout to `app/schemas/`; commit it.
- The database passphrase is random, wrapped by an Android Keystore key (`storage/DatabaseKey.kt`). Never log it, store it in plain form or back it up.
- Release builds produce one APK per processor type (`splits.abi` in `app/build.gradle.kts`). `adb` commands and `just dev` must name one device with `ANDROID_SERIAL` when several are attached.
- Test reports (call and delivery quality, the rating after a call) are temporary debugging for the first versions. Keep that code in one package so it can be deleted whole; do not build other features on it.
- Icons are Material Symbols copied one by one into `res/drawable` as `ic_<name>.xml`, with the `android:tint` line removed. No icon library is used.
- `app/src/main/kotlin/app/chirkut/sample/SampleData.kt` holds the sample chats and people for the screens listed above.
- Each GitHub release also carries the APKs as `chirkut-arm64-v8a.apk` and `chirkut-armeabi-v7a.apk`, names without the version: the invite and guest messages and the invite web page link them through `releases/latest/download/` (`update/ReleaseSource.kt`).
- CI: none. The owner declined it on 2026-11-20; do not offer it again unasked.
- Licence: MIT, kept by the owner on 2026-11-20. An AGPL dependency such as libsignal conflicts with it.

## Notes
- Decisions and anything longer live in `docs/`; read only when relevant.
