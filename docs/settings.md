# Settings

Every setting the app offers, grouped as on the Settings screen. A setting
that is not listed here does not exist. The owner asked on 2026-11-20 for a
setting wherever a person could reasonably want a choice.

## Profile

| Setting | Choices | Default |
|---|---|---|
| Photo | a picture, or none | none |
| Name | text | asked on joining |
| About | text, optional | empty |

## Permissions

Notifications, Show on lock screen, Autostart (only on phones that have it), Microphone and
Run in background. A row has a tick when the phone allows it, else the button Allow.
On vivo and iQOO phones Show on lock screen also covers the phone's own switches for it.
Autostart has Check, because its state cannot be read. Test ring rings after ten seconds,
so the person can lock the phone and see whether the call shows. It puts Chirkut in the
background first, as it is when a real call comes.

| Setting | Choices | Default |
|---|---|---|
| Stay connected | on, off; keeps Chirkut running, with a notification | off |

A phone that limits running in the background is not counted among the settings to
change. Turning Stay connected on while it does also asks to allow it.

## Chats

| Setting | Choices | Default |
|---|---|---|
| Disappearing messages for new chats | Off, 1 hour, 1 day, 7 days, 30 days, 90 days, Other | Off |
| Disappearing messages in one chat | the same list, set from the chat | the value above |
| Read marks | on, off | on |
| Link previews | on, off | on |
| Save received photos to gallery | on, off | off |
| Remove media after | 1 week, 1 month, 3 months, Never | Never |
| Mute a person or a group, set from their page | on, off; silences messages, not calls | off |
| Chat skin in one chat, for me only | Same as the chat, Chirkut, River, Mustard field, Flame tree, Tea garden, Dusk | Same as the chat |
| Chat skin in one chat, for everyone in it | the six skins; any member may choose, none in the chat with oneself | none chosen |

## Calls

| Setting | Choices | Default |
|---|---|---|
| Ring for calls | on, off | on |
| Hide my internet address | on, off | off |
| Ringtone | the app's tone or a phone tone | the app's tone |
| Vibrate | on, off | on |
| Silence unknown callers | on, off | off |
| Low data | Always, On mobile data only, Off | Off |

## Notifications

| Setting | Choices | Default |
|---|---|---|
| Messages, Groups, Notices | on or off each | all on |
| Sound | the phone's tone or another one | the phone's tone |
| Show | Name and message, Name only, Nothing | Name and message; the lock screen shows only "New message" |
| Quiet hours | off, or a start and an end time | off |
| Calls can ring during quiet hours | on, off | on |

## Privacy

| Setting | Choices | Default |
|---|---|---|
| App lock | on, off; uses the phone's fingerprint or screen lock | off |
| Lock after | At once, 1 minute, 5 minutes, 30 minutes | 1 minute |
| Block screenshots | on, off | off |
| Blocked | a list of people | empty |

## Appearance

| Setting | Choices | Default |
|---|---|---|
| Language | English, বাংলা | English |
| Theme | Same as phone, Light, Dark | Same as phone |
| Text size | Small, Default, Large, Larger, Largest; applied on top of the phone's own text size | Default |
| Chat skin | Same as each chat, or one of the six skins, for all chats on this phone | Same as each chat |

## Community

The Communities screen lists a person's communities and offers Join a community and
Start a community. Each opens its own page, where any member finds Notices, Admins and
these. Leave removes its chats from the phone. The only admin first makes someone else
admin, unless nobody else is left.

| Setting | Choices | Default |
|---|---|---|
| Mute | on, off; silences messages, not calls | off |
| Leave | an action, asked once | |
| Name | text, for everyone; only the founder | asked at the start |
| Admins | add or remove an admin; only an admin | the founder |
| Skin | the six skins; only an admin chooses, and it travels in the notices | none chosen |
| Invite link | New link on the Invite page ends the old one | for up to 50 people and 7 days |
| Backup copy | in a home of one's own or a new one; only an admin, with two admins or while the community is being deleted; the owner approves it once | none |
| Delete community | an action, asked once; only the owner of the home | 7 days' notice, or at once when nobody else is in it or a copy exists |
| Keep it | an action; ends a planned deletion; only the owner of the home | |

## My homes

A home is a server this person owns; it can hold several communities.

| Setting | Choices | Default |
|---|---|---|
| Set up a home, I have a home | a new one at Cloudflare, or the address and owner code of one | none |
| Update home | an action, for all communities of the home | |
| Owner code | shown after the screen lock | |
| Remove home | an action, asked once; deletes the empty home at Cloudflare | |

## Test reports

Only in test builds, and removed with the feature.

| Setting | Choices | Default |
|---|---|---|
| Send reports | on, off | asked once at first start |
| Ask after each call | on, off | on |

## Media and about

The app removes downloaded photos and files older than the chosen age each
time it starts. A removed file downloads again when its message is opened.
About shows the version, the
check for updates, the licences and the link to the source code.
