package app.chirkut.messaging

// Questions the screens ask about the community's members and chats.

suspend fun ChatService.nameOf(memberKey: String): String? =
    members.contact(memberKey.hexToBytes())?.name

suspend fun ChatService.isSelfAdmin(): Boolean = members.isAdmin(ownKey.hexToBytes())

suspend fun ChatService.announcementsChatId(): String? = storage.chats.announcementsId()
