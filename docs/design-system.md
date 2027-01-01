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
| surfaceContainerLow | #FAF8F3 | #152222 | bottom sheets |
| surfaceContainer | #F2EEE5 | #152222 | navigation bar |
| surfaceContainerHigh, surfaceContainerHighest | #EEEAE0 | #223333 | file icon, poll track, a switch that is off |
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

## Chat skins

A chat is drawn in one of six skins: Chirkut (the colours above, no motif), River,
Mustard field, Flame tree, Tea garden and Dusk. A skin sets the ground of the
messages, a motif behind them, both bubbles, the colours drawn on them, and the frame
around them. Dialogs and sheets opened from the bars keep the app's colours. Each skin
has a light and a dark set; the Theme setting picks the set, as it does for the app.

The frame is the app bar, the composer and the system bar areas. It takes the Pattern
colour, and the messages sit between the bars in a panel with 24dp corners, which also
cuts off the motif. On the frame, text uses Text and Second line. The send and
voice-note buttons use Accent with an icon in Ground. The message field and the menu
use Other bubble. The field's border, the selection bar and the recording card's quiet
button use Own bubble. Chirkut has no frame: its bars have the colour of its ground, and
its panel has square corners.

The motif is sparse, static and one quiet tone, drawn with Compose, and does not
scroll: waves for River, small dots for Mustard field, five-petal flowers for Flame
tree, leaves for Tea garden, sparse dots for Dusk. Its tone is 1.1 to 1.2 against the
ground.

| Skin | Theme | Ground | Pattern | Own bubble | Own text | Other bubble | Text | Second line | Accent |
|---|---|---|---|---|---|---|---|---|---|
| Chirkut | Light | #FAF8F3 | none | #D3ECEA | #0B2A29 | #FFFFFF | #162524 | #536563 | #007F7B |
| Chirkut | Dark | #0F1A1A | none | #0E4B48 | #E3F5F3 | #182626 | #E3EEEC | #9DB3B0 | #5CCFC8 |
| River | Light | #E8F1F4 | #D6E6EC | #BFDDE8 | #0E2A36 | #F7FBFC | #14262E | #41565F | #00677F |
| River | Dark | #0E1C22 | #16292F | #1D4553 | #E1F2F8 | #172B33 | #E3EEF2 | #9DB6BF | #7FD0E6 |
| Mustard field | Light | #FBF3D6 | #F1E2A8 | #F4DD7A | #2E2500 | #FFFDF4 | #2A2410 | #5E5224 | #7A5C00 |
| Mustard field | Dark | #1C1A0D | #272410 | #5A4A0E | #FFF3C4 | #2A2713 | #F3EDD2 | #D2C98F | #F2D14E |
| Flame tree | Light | #FBEDE6 | #F4D8CC | #F6CDBD | #3A1409 | #FFF9F6 | #2E1A14 | #664538 | #A82B14 |
| Flame tree | Dark | #1F1210 | #2B1915 | #6B2A1B | #FFE6DD | #301A15 | #F6E6E0 | #C9A79D | #FF9E85 |
| Tea garden | Light | #EAF3E6 | #D8E8D2 | #C9E3C0 | #11260F | #FAFDF8 | #162615 | #415741 | #1F6B25 |
| Tea garden | Dark | #101B10 | #182818 | #2B5A2C | #E6F6E0 | #1B2C1B | #E4EFE1 | #B9D0B5 | #8BD48F |
| Dusk | Light | #EEEAF6 | #DDD6EC | #D9D0F0 | #1E1637 | #FBFAFE | #1D1A2B | #504A68 | #5033A0 |
| Dusk | Dark | #15121F | #1E1A2C | #473A7A | #EEE8FF | #231E35 | #E9E5F5 | #C4BCDD | #B7A1FF |

Second line is `onSurfaceVariant`, used for times and sender names. Accent is
`primary`: the read ticks on own bubbles and links. Every pair below is a contrast
ratio. Text pairs are 4.5 or more, and the accent on own bubbles is 3 or more.

| Skin | Theme | Own text on own | Text on other | Text on own | Text on ground | Second line on own | on other | on ground | Accent on own | Accent on other |
|---|---|---|---|---|---|---|---|---|---|---|
| Chirkut | Light | 12.3 | 15.9 | 12.8 | 14.9 | 5.0 | 6.2 | 5.8 | 3.9 | 4.9 |
| Chirkut | Dark | 8.8 | 13.2 | 8.4 | 15.0 | 4.5 | 7.1 | 8.0 | 5.3 | 8.3 |
| River | Light | 10.5 | 15.0 | 10.9 | 13.6 | 5.4 | 7.4 | 6.7 | 4.5 | 6.2 |
| River | Dark | 9.0 | 12.4 | 8.8 | 14.7 | 4.9 | 6.9 | 8.2 | 5.9 | 8.4 |
| Mustard field | Light | 11.2 | 15.2 | 11.4 | 13.9 | 5.7 | 7.6 | 7.0 | 4.6 | 6.1 |
| Mustard field | Dark | 7.8 | 12.8 | 7.4 | 14.8 | 5.2 | 8.9 | 10.4 | 5.8 | 10.0 |
| Flame tree | Light | 11.2 | 15.8 | 11.3 | 14.4 | 5.8 | 8.1 | 7.4 | 4.8 | 6.7 |
| Flame tree | Dark | 8.9 | 13.5 | 8.8 | 15.0 | 4.8 | 7.4 | 8.2 | 5.3 | 8.2 |
| Tea garden | Light | 11.6 | 15.5 | 11.5 | 14.0 | 5.7 | 7.7 | 6.9 | 4.8 | 6.4 |
| Tea garden | Dark | 7.2 | 12.5 | 6.8 | 14.9 | 4.9 | 9.0 | 10.7 | 4.6 | 8.4 |
| Dusk | Light | 11.6 | 16.4 | 11.5 | 14.4 | 5.6 | 8.0 | 7.0 | 6.1 | 8.7 |
| Dusk | Dark | 8.2 | 13.0 | 7.9 | 14.9 | 5.4 | 8.9 | 10.2 | 4.4 | 7.3 |

The pairs on the frame. Text pairs are 4.5 or more, and icons are 3 or more. Delete is
the `error` icon on the selection bar.

| Skin | Theme | Text on frame | Second line on frame | Icon on button | Delete on selection bar |
|---|---|---|---|---|---|
| River | Light | 12.2 | 6.0 | 5.6 | 4.6 |
| River | Dark | 12.8 | 7.1 | 10.0 | 6.1 |
| Mustard field | Light | 11.9 | 6.0 | 5.6 | 4.8 |
| Mustard field | Dark | 13.3 | 9.3 | 11.6 | 5.1 |
| Flame tree | Light | 12.2 | 6.3 | 6.1 | 4.5 |
| Flame tree | Dark | 13.8 | 7.6 | 9.1 | 6.3 |
| Tea garden | Light | 12.4 | 6.2 | 5.8 | 4.7 |
| Tea garden | Dark | 13.1 | 9.4 | 10.0 | 4.8 |
| Dusk | Light | 12.1 | 5.9 | 7.6 | 4.4 |
| Dusk | Dark | 13.7 | 9.3 | 8.4 | 5.7 |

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
- A filled button is the one thing a screen or a question is for. A pale button is an
  action in a row or beside the filled one. A text button is the way out or a lesser
  choice. A red one stands only in the question asked before something is lost.
- The action of a question names what it does, never OK.
- A button shows an icon alone only for a sign everyone knows: call, video, back, search,
  send. Any other action has a word.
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
  the community switcher in its app bar and one floating button. The switcher offers All and
  each community, and rules all three tabs. Under All, a row in Chats and Calls names its
  community, People has a part for each, and the floating button first asks which one. With
  one community there is no All.
- Chats: a pale strip with the last notice of a community, only where one was posted,
  then the chats. A call with a person counts as the latest event of their chat, and
  missed calls not looked at yet count as unread. Notices are opened from the page of the community.
- Above the chats, a pale strip stays for as long as the phone hides calls while locked.
  It opens Permissions. The same strip tells that a community is being deleted, moved to its
  backup copy or was deleted, and that an admin asks to keep a copy, with the button that
  answers it. Once a community was deleted, its chats can only be read.
- Holding a chat in the list selects it; a tap then selects more. The bar has the count, Mute
  and Delete. Delete asks once and clears the chat on this phone only.
- People begins with this member, marked (me).
- While an admin has not let the person into their first community, Chats names it and says
  that it waits. The tabs, Settings, Join and Start stay in reach.
- First launch asks for the name, which is required, and a photo. Then Chats offers Join and
  Start.
- Join a community: the invite link field with Paste, then Scan code. An opened or scanned
  link skips this screen: it shows the name of the community and Join.
- Start a community: a person who has a home chooses between it and a new one. A new home
  has one page for each step, with the count of steps on top: make an account, get the
  code, paste it. Cloudflare's own buttons are shown as pictures, in its words. Setting up
  lists its stages and marks the one that failed.
- Invite people: with several communities the button first asks which one, whatever the tab
  shows. The title and Share name it. It is the same link each time, for up to 50 people and
  7 days, until the admin makes another with New link.
- My homes: a row for each home with the count of its communities, then Set up a home and I
  have a home. The page of a home lists its communities, then Start a community here, Update
  home and Owner code. Remove home is last and works only on an empty home.
- Settings: the profile, then one line for each group, with its icon. A row is one line:
  what it is on the left, its present value or a switch at the right end. A second line
  stands only where the effect would surprise, as at Stay connected.
- Page of a person, a group or a community: photo, name and one line, then the main
  actions as tiles, then rows. What loses something is last, in the error colour. A person's
  page ends with the calls with them. A tap on the title of a chat opens it.
- New chat: a search field, the rows New group, Scan code and Guest link, then Notes to
  yourself and everyone by name.
- Code: Scan and My code on one page.
- Calls: a heading for each day. Calls in a row with one person and one result share a
  row with their count. The pale button at the end calls back.
- Conversation: app bar with name, call and video; messages; a composer with one
  text field, which holds attach and the camera, and beside it a pale voice-note
  button. Once something is written, the solid Send takes its place and the camera
  goes. A long press selects a message and opens a list of words beside it: Reply,
  Copy, Save to gallery, Share, Info. The selection bar has the count, Forward and
  Delete, which also work on several messages. Each day has a heading. Three or more
  answered calls in a row fold into one line that a tap opens. Missed calls in a row
  share a line that stands out and has Call back.
- Photos and videos: a tap opens them in full on black in both themes, with Back and, where
  sharing makes sense, Share. Two fingers or a double tap zoom a photo. A video has play or
  pause, a slider and the time. The photo on the page of a person and on the own profile
  opens the same way.
- Notices: a list, newest first, each with its text and photos, then who posted it and when. Only an
  admin sees the pencil button.
- Call and Incoming call: full-screen, no app bar. The photo sits in the
  centre of the watermark, the name and one state line below it. At the bottom,
  Mute, Speaker, Video and Add stand in one row, and End call has a wide button
  of its own below them. With a headset connected, Speaker becomes Sound and
  opens a list of the places the sound can go. A switch that is on is solid in the text colour. An
  arrow at the top left goes back to the chats, on a locked phone only after
  unlocking. An incoming call has Decline and Answer side by side, each with its
  word inside, and above them Message, which declines with a short message, and
  the camera choice of a video call. While more than two people are connected,
  End on the phone of the person who started the call puts Leave call, End for
  everyone and Cancel in the place of the controls.
- Video call: dark in both themes. The name and the controls go four seconds after
  the last touch, and a tap brings them back; they stay for a screen reader. Our
  own picture starts at the bottom right, with the switch camera button on it. With
  more than one other person, everyone has a tile, ours too. On a weak connection a
  strip (#FFF3C4 with #2E2500) offers Voice only, which stops the pictures both ways.
- In a call with several people, an outline in `primary` marks who speaks, and a
  crossed microphone, or Muted under the photo, who is muted.
- A call from this phone that nobody took ends on a screen with the reason, Message and
  Call again: No answer when the other phone rang, Did not reach the phone when it never
  did. A call the person gives up while it rings just closes.
- A call with one person that connected closes its screen when it ends. If the app is on
  screen, a sheet then shows the name and the length, with Voice call and Video call side by
  side and Close below them. Close is where End call was, so a second tap on End calls nobody.
- During a call, a bar in the primary colour under the app bar of Chats, Calls
  and People names the call and its state. A tap on it returns to the call.
- Without a call, a bar in `primaryContainer` in the same place offers a new
  version of the app and follows its download.
- Forms (Join, Your profile, New notice): fields from the top, the primary
  button at the bottom or in the app bar.

## Gates

A test fails on a size, colour or text literal outside `ui/theme` and
`res/values/strings.xml`. Allowed raw dp values are 2, 4, 6 and 10. Allowed
radii are 8, 12, 16 and full. Allowed type sizes are the Material 3 roles.
`DesignGateTest` runs these checks in `just check`.
