package app.chirkut.messaging

import android.util.Log
import app.chirkut.community.Delivery
import app.chirkut.community.ServerException
import app.chirkut.storage.ChatKind
import app.chirkut.storage.StoredChat
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.withLock

// A name for the announcements chat that is stored but never shown: the screens use their own
// words for it.
private const val TAG = "ChatStarting"
private const val ANNOUNCEMENTS_TITLE = "announcements"
private const val SELF_TITLE = "self"
private const val TYPE_GROUP = "group"
private const val TYPE_ANNOUNCEMENTS = "announcements"

/** The chat with this person, started if there is none. */
suspend fun ChatService.startPerson(contact: Contact): String {
    val key = contact.key.toHex()
    storage.members.personChatWith(key)?.let { return it }
    // Two starts at once, such as from a double tap, must not make two chats.
    return startingPerson.withLock {
        storage.members.personChatWith(key)
            ?: startChat(contact.name, ChatKind.Person, listOf(contact))
    }
}

suspend fun ChatService.startGroup(title: String, contacts: List<Contact>): String =
    startChat(title, ChatKind.Group, contacts)

/**
 * The chat with oneself, made the first time. It has no encrypted group: what is written in
 * it stays on this phone. Its title is never shown; the screens name it themselves.
 */
suspend fun ChatService.startSelf(): String {
    storage.chats.selfId()?.let { return it }
    val chatId = newId()
    storage.chats.save(
        StoredChat(id = chatId, title = SELF_TITLE, kind = ChatKind.Self, groupState = null)
    )
    storage.members.replace(chatId, listOf(ownKey))
    return chatId
}

/** The announcements chat holds every member. Only an admin starts it. */
suspend fun ChatService.startAnnouncements(): String =
    startChat(ANNOUNCEMENTS_TITLE, ChatKind.Announcements, members.everyone())

/** Gives a group another name, for everyone in it. Throws as Messenger.send does. */
suspend fun ChatService.renameGroup(chatId: String, title: String) {
    val info = ChatInfoBody(newId(), System.currentTimeMillis(), title, TYPE_GROUP)
    session.messenger.send(chatId, encodeContent(info), Delivery.Quiet)
    storage.chats.setInfo(chatId, title, ChatKind.Group)
}

/** Tells the members of a group or the announcements chat what it is called. */
internal suspend fun ChatService.sendInfo(chatId: String, title: String, kind: ChatKind) {
    val type = if (kind == ChatKind.Announcements) TYPE_ANNOUNCEMENTS else TYPE_GROUP
    send(chatId, ChatInfoBody(newId(), System.currentTimeMillis(), title, type))
}

/**
 * Adds people to a chat that exists. Throws like [startChat]. What was said before does not
 * reach them, so the chat's name and skin are sent again.
 */
suspend fun ChatService.addPeople(chatId: String, contacts: List<Contact>) {
    session.messenger.addMembers(chatId, contacts.map { it.key })
    val chat = storage.chats.chat(chatId) ?: return
    sendInfo(chatId, chat.title, chat.kind)
    val skin = storage.skins.shared(chatId) ?: return
    send(chatId, SkinBody(newId(), System.currentTimeMillis(), skin))
}

/** A chat and a call keep a copy of the person's name, so a member's new name is copied again. */
suspend fun ChatService.followMemberNames() {
    for (member in members.everyone()) {
        val key = member.key.toHex()
        storage.calls.renamePerson(key, member.name)
        val chatId = storage.members.personChatWith(key) ?: continue
        if (storage.chats.chat(chatId)?.title != member.name) {
            storage.chats.setInfo(chatId, member.name, ChatKind.Person)
        }
    }
}

/**
 * Adds the members who are not in the announcements chat yet, such as people let in after it
 * was started. Only an admin's phone does it.
 */
suspend fun ChatService.addNewMembersToAnnouncements() {
    val chatId = storage.chats.announcementsId() ?: return
    if (!isSelfAdmin()) return
    val inChat = storage.members.keys(chatId).toSet()
    for (member in members.everyone().filter { it.key.toHex() !in inChat }) {
        addToAnnouncements(chatId, member)
    }
}

// One at a time, so a member without a key package does not hold back the others.
private suspend fun ChatService.addToAnnouncements(chatId: String, member: Contact) {
    try {
        addPeople(chatId, listOf(member))
    } catch (e: ServerException) {
        Log.w(TAG, "a member was not added to the announcements chat", e)
    } catch (e: IllegalStateException) {
        Log.w(TAG, "a member was not added to the announcements chat", e)
    }
}
