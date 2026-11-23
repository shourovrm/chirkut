package app.chirkut.messaging

import app.chirkut.storage.ChatKind

// Questions the screens ask about the community's members and chats.

suspend fun ChatService.nameOf(memberKey: String): String? =
    members.contact(memberKey.hexToBytes())?.name

suspend fun ChatService.isSelfAdmin(): Boolean = members.isAdmin(ownKey.hexToBytes())

suspend fun ChatService.announcementsChatId(): String? = storage.chats.announcementsId()

/** The other member of a chat with one person. Null for a group. */
suspend fun ChatService.otherPersonOf(chatId: String): ByteArray? =
    storage.members.keys(chatId).singleOrNull { it != ownKey }?.hexToBytes()

/**
 * The photo of the other member of a chat with one person, or one's own in the chat with
 * oneself. Null for a group or no photo.
 */
suspend fun ChatService.photoOfPerson(chatId: String): SealedFile? {
    val person = when (storage.chats.chat(chatId)?.kind) {
        ChatKind.Person -> otherPersonOf(chatId)
        ChatKind.Self -> ownKey.hexToBytes()
        else -> null
    }
    return person?.let { members.contact(it) }?.photo
}
