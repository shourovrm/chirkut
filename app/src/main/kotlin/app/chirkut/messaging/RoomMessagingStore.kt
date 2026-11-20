package app.chirkut.messaging

import app.chirkut.encryption.OwnKeyPackage
import app.chirkut.storage.ChatDao
import app.chirkut.storage.ChatKind
import app.chirkut.storage.ChatMemberDao
import app.chirkut.storage.ChatSettings
import app.chirkut.storage.KeyPackageDao
import app.chirkut.storage.MessageDao
import app.chirkut.storage.MessageState
import app.chirkut.storage.StoredBody
import app.chirkut.storage.StoredChat
import app.chirkut.storage.StoredKeyPackage
import app.chirkut.storage.StoredMessage

/**
 * The MessagingStore on the encrypted database. contacts finds a member's name and delivery
 * token in the member table.
 */
class RoomMessagingStore(
    private val chats: ChatDao,
    private val members: ChatMemberDao,
    private val messages: MessageDao,
    private val keyPackages: KeyPackageDao,
    private val contacts: suspend (ByteArray) -> Contact?
) : MessagingStore {
    override suspend fun groupState(chatId: String): ByteArray? = chats.groupState(chatId)

    // A chat that arrives by welcome has no row yet: it starts unnamed and ChatService names it.
    override suspend fun saveGroupState(chatId: String, state: ByteArray) {
        val chat = chats.chat(chatId)
        chats.save(
            StoredChat(
                id = chatId,
                title = chat?.title.orEmpty(),
                kind = chat?.kind ?: ChatKind.Group,
                groupState = state,
                settings = chat?.settings ?: ChatSettings()
            )
        )
    }

    override suspend fun chatMembers(chatId: String): List<ByteArray> =
        members.keys(chatId).map { it.hexToBytes() }

    override suspend fun saveChatMembers(chatId: String, memberKeys: List<ByteArray>) =
        members.replace(chatId, memberKeys.map { it.toHex() })

    override suspend fun contact(memberKey: ByteArray): Contact? = contacts(memberKey)

    override suspend fun saveOwnKeyPackage(keyPackage: OwnKeyPackage) =
        keyPackages.save(StoredKeyPackage(0, keyPackage.publicBytes, keyPackage.privateBytes))

    override suspend fun ownKeyPackages(): List<OwnKeyPackage> =
        keyPackages.all().map { OwnKeyPackage(it.publicBytes, it.privateBytes) }

    override suspend fun deleteOwnKeyPackage(keyPackage: OwnKeyPackage) =
        keyPackages.delete(keyPackage.publicBytes)

    /**
     * Keeps the contents that are shown as messages. Votes, read marks, chat names and calls
     * are not messages: ChatService applies them from the items Messenger.collect returns.
     */
    override suspend fun saveReceived(item: ChatItem) {
        val content = decodeContent(item.content)
        if (!content.isShown) return
        val body = StoredBody(content.at, content.kind, item.content.decodeToString())
        val sender = item.senderKey.toHex()
        val message = StoredMessage(content.id, item.chatId, sender, body, MessageState.Delivered)
        messages.insert(message)
    }
}
