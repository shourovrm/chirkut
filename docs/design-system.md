System: material3

# Design system

Sizes, spacing and controls are Material Design 3 as shipped in
`androidx.compose.material3`. The Direction section holds the choices
Material leaves open. This file wins over any default. The owner approved
the mockups on 2026-11-20.

## Direction

- Typeface: Inter, weights 400, 500 and 600, for every type role and for the
  wordmark. Bangla text uses Noto Sans Bengali, the phone's own Bangla font.
- Shape: messages 8dp. Buttons, text fields, avatars and icon containers 12dp.
  Floating action button and call buttons 16dp. Chips 8dp. Unread counts and
  the navigation indicator are fully round.
- Density: list rows are 72dp with two lines, 56dp with one, 88dp for the
  profile row in Settings. Lists have no dividers. Notices are separated by a
  1dp line in `outlineVariant`.
- Motion: fast and unnoticed. Screens slide sideways in 200 ms: forward from the right, back to the right, the back gesture too; no bounce or spring.
- Logo: the medallion in teal #03918D, yellow #FDE504 and pink #FB046B. These
  three values appear only in the logo. The app icon background and the light
  splash background are #F3EFE8. The dark splash background is `surface`.

## Colour

Wallpaper-based dynamic colour is off: the palette below is the brand.

| Role | Light | Dark | Use |
|---|---|---|---|
| surface | #FAF8F3 | #0F1A1A | screen ground, app bar |
| surfaceContainerLowest | #FFFFFF | #182626 | other people's messages, text fields |
| surfaceContainer | #F2EEE5 | #152222 | navigation bar |
| surfaceContainerHigh | #EEEAE0 | #223333 | file icon, poll track |
| onSurface | #162524 | #E3EEEC | text |
| onSurfaceVariant | #536563 | #9DB3B0 | second line, times, icons |
| outlineVariant | #DDD8CC | #2C403F | lines |
| primary | #007F7B | #5CCFC8 | filled button, floating button, links |
| onPrimary | #FFFFFF | #00302E | |
| primaryContainer | #D3ECEA | #0E4B48 | your messages, tonal button, selection |
| onPrimaryContainer | #0B2A29 | #E3F5F3 | |
| tertiary | #D4045C | #FF7FB0 | unread counts only |
| onTertiary | #FFFFFF | #4A0020 | |
| error | #B3261E | #FFB4AB | missed-call icon, field errors |

The call screens carry a watermark: the logo's four petals, drawn from the
vector logo in one tone, complete inside the 16dp screen margins. The light theme uses
ground #FAF8F3 and watermark #EFE9DC. The dark theme uses ground #0B4F4C and
watermark #12615D with white text. The end and decline buttons are #C62828
with a white icon. Avatars without a photo use one
of #007F7B, #C2306C, #8A6800, #5868B8, #8756A6 with white initials. Every text
pair above measures 4.5:1 or more.

## Type

Material 3 roles, unchanged in size and line height. Titles (titleLarge,
headlineMedium) use weight 600. titleMedium and the label roles use 500. Body
roles use 400. A chat name is titleMedium, its second line bodyMedium, a
message bodyLarge, a time labelSmall.

## Space

The base unit is 8dp. Spacing tokens are 8, 16, 24, 32, 40, 48, 56, 64.
The screen margin is 16dp under 600dp of width and 24dp from 600dp.

## Controls

- Buttons are 40dp high, text fields 56dp, the navigation bar 80dp.
- A text field is filled with `surfaceContainerLowest` and has a 1dp line in
  `outlineVariant`. The line becomes 2dp in `primary` while the field has
  focus. No field uses a dark outline at rest.
- Every touch target is at least 48 by 48dp, with 8dp between targets.
- One primary action per screen, always visible. Its label is a verb in
  sentence case, one to three words.
- A destructive action uses the error colour on its icon and asks once before
  it acts.
- Status colour sits on icons and counts, never on a line of text.
- Screens draw edge to edge and respect the system bars and the keyboard.

## Layout of the screens

- Chats, Calls and People are the three navigation bar destinations. Each has
  the community switcher in its app bar and one floating button.
- Conversation: app bar with name, video and call; messages; a composer with
  attach, a text field and a voice-note button.
- Announcements: notices in a list, newest first. Only an admin sees the
  New notice button.
- Call and Incoming call: full-screen, no app bar. The photo sits in the
  centre of the watermark, the name and one state line below it, and the
  controls in one row at the bottom.
- Profile: photo, name and about line, then Message, Call and Video.
- Forms (Join, Your profile, New notice): fields from the top, the primary
  button at the bottom or in the app bar.

## Gates

A test fails on a size, colour or text literal outside `ui/theme` and
`res/values/strings.xml`. Allowed raw dp values are 2, 4, 6 and 10. Allowed
radii are 8, 12, 16 and full. Allowed type sizes are the Material 3 roles.
`DesignGateTest` runs these checks in `just check`.
