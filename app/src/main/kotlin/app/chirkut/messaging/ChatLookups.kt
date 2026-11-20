package app.chirkut.messaging

// Questions the screens ask about the community's members and chats.

suspend fun ChatService.nameOf(memberKey: String): String? =
    members.contact(memberKey.hexToBytes())?.name

suspend fun ChatService.isSelfAdmin(): Boolean = members.isAdmin(ownKey.hexToBytes())

suspend fun ChatService.announcementsChatId(): String? = storage.chats.announcementsId()

/** The other member of a chat with one person. Null for a group. */
suspend fun ChatService.otherPersonOf(chatId: String): ByteArray? =
    storage.members.keys(chatId).singleOrNull { it != ownKey }?.hexToBytes()
