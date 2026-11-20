package app.chirkut.messaging

import app.chirkut.storage.ChatKind

// A name for the announcements chat that is stored but never shown: the screens use their own
// words for it.
private const val ANNOUNCEMENTS_TITLE = "announcements"

/** The chat with this person, started if there is none. */
suspend fun ChatService.startPerson(contact: Contact): String =
    storage.members.personChatWith(contact.key.toHex())
        ?: startChat(contact.name, ChatKind.Person, listOf(contact))

suspend fun ChatService.startGroup(title: String, contacts: List<Contact>): String =
    startChat(title, ChatKind.Group, contacts)

/** The announcements chat holds every member. Only an admin starts it. */
suspend fun ChatService.startAnnouncements(): String =
    startChat(ANNOUNCEMENTS_TITLE, ChatKind.Announcements, members.everyone())
