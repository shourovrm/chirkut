package app.chirkut.messaging

import app.chirkut.appearance.ChatSkin
import app.chirkut.community.Delivery
import app.chirkut.storage.ChatKind
import app.chirkut.storage.ChatSkinIds
import kotlinx.coroutines.flow.Flow

/** The skins chosen for the chat. */
fun ChatService.skins(chatId: String): Flow<ChatSkinIds> = storage.skins.observe(chatId)

/** The id of the community's skin, or null when no admin has chosen one. */
fun ChatService.communitySkin(): Flow<String?> = storage.skins.observeCommunity()

/**
 * Sets the skin everyone in the chat sees. Any member of a chat may, as for its name. It is
 * kept once it was sent, so this phone does not show a skin the others never got; a failure
 * throws as Messenger.send does. This phone's own skin for the chat would hide it, so it goes.
 */
suspend fun ChatService.setSharedSkin(chatId: String, skin: ChatSkin) {
    val content = SkinBody(newId(), System.currentTimeMillis(), skin.id)
    session.messenger.send(chatId, encodeContent(content), Delivery.Quiet)
    storage.skins.setShared(chatId, skin.id)
    storage.skins.setOwn(chatId, null)
}

/**
 * Sets the skin of the whole community. Only an admin may. It travels in the announcements
 * chat, which is started when there is none, and throws as starting a chat does.
 */
suspend fun ChatService.setCommunitySkin(skin: ChatSkin) {
    check(isSelfAdmin()) { "only an admin sets the skin of the community" }
    setSharedSkin(announcementsChatId() ?: startAnnouncements(), skin)
}

/** Sets this phone's own skin for the chat; null goes back to the skin it would have. */
suspend fun ChatService.setOwnSkin(chatId: String, skin: ChatSkin?) =
    storage.skins.setOwn(chatId, skin?.id)

/** Keeps a skin another member chose. In the announcements chat only an admin's counts. */
internal suspend fun ChatStorage.saveSkin(chatId: String, skin: SkinBody, fromAdmin: Boolean) {
    val known = ChatSkin.fromId(skin.skin) ?: return
    val allowed = fromAdmin || chats.chat(chatId)?.kind != ChatKind.Announcements
    if (allowed) skins.setShared(chatId, known.id)
}
