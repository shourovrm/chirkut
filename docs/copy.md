# Copy

The words on screen follow one vocabulary and a few rules, in English and in
Bangla. Bangla strings are written as Bangla, not translated word for word.

## Vocabulary

| Word | Meaning |
|---|---|
| community | the group a person joined, such as a lane or a building |
| admin | a member who approves people and posts notices |
| member | anyone in the community |
| Announcements | the place where admins post |
| notice | one post in Announcements |
| chat | a conversation with one person or a group |
| message | one item in a chat |
| voice note | a recorded message |
| call, video call | a live conversation |
| poll | a question with choices |
| event | a notice with a date and a place |
| invite | the code or link that lets a person join |
| security code | the QR code and number two people compare to confirm each other |
| verified | the mark on a person whose security code was checked |
| profile | a member's photo, name and about line |
| low data | the mode that saves mobile data |

## Words that never appear on screen

server, key, key pair, relay, node, sync, token, session, payload, protocol,
push, MLS, WebRTC, TURN, error code. "End-to-end encrypted" is the one
allowed technical phrase.

## Rules

- A label is a noun phrase of at most three words. It is never a question.
- A button is a verb, or a verb and its object: Join, Post, Add photo.
- A hint is one line of at most twelve words that states the effect. It is
  present only where the label is not enough. Most fields have none.
- A status line says what happened, then what the person can do.
- An error names what failed and offers one action.
- One calm voice. No jokes, no exclamation marks, no "please", no "oops".
- Sentence case everywhere. Names of people and communities keep their own
  capitals.
- Numbers a person cannot act on stay out of the main screens.
- Times are short: 9:12, Yesterday, Mon, 12 Nov.
- In a settings row the second line is the current value and nothing else.
  A row that needs a sentence to be understood gets a clearer label instead.

## Changed strings

None yet. `CopyTest` scans the string files for the words listed above.
