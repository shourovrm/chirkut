package app.chirkut.messaging

import android.util.Log
import androidx.room.withTransaction
import app.chirkut.community.toBase64Url
import app.chirkut.encryption.OwnKeyPackage
import app.chirkut.storage.ChatKind
import app.chirkut.storage.ChatSettings
import app.chirkut.storage.ChirkutDatabase
import app.chirkut.storage.MessageState
import app.chirkut.storage.StoredBody
import app.chirkut.storage.StoredChat
import app.chirkut.storage.StoredItem
import app.chirkut.storage.StoredKeyPackage
import app.chirkut.storage.StoredMessage
import app.chirkut.storage.outsider
import org.json.JSONException

private const val TAG = "RoomMessagingStore"

/**
 * The MessagingStore on the encrypted database. contacts finds a member's name and delivery
 * token in the member table.
 */
class RoomMessagingStore(
    private val database: ChirkutDatabase,
    private val contacts: suspend (ByteArray) -> Contact?
) : MessagingStore {
    private val chats = database.chatDao()
    private val members = database.chatMemberDao()
    private val messenger = database.messengerDao()
    private val people = database.communityMembers()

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
        messenger.save(StoredKeyPackage(0, keyPackage.publicBytes, keyPackage.privateBytes))

    override suspend fun ownKeyPackages(): List<OwnKeyPackage> =
        messenger.keyPackages().map { OwnKeyPackage(it.publicBytes, it.privateBytes) }

    override suspend fun deleteOwnKeyPackage(keyPackage: OwnKeyPackage) =
        messenger.deleteKeyPackage(keyPackage.publicBytes)

    override suspend fun saveReceived(item: ChatItem, chatState: ByteArray) {
        val sender = item.senderKey.toHex()
        val waiting = StoredItem(0, item.chatId, sender, item.receivedAtMillis, item.content)
        val message = shownMessage(item, sender)
        database.withTransaction {
            saveGroupState(item.chatId, chatState)
            messenger.save(waiting)
            if (message != null) database.messageDao().insert(message)
        }
    }

    override suspend fun isBlocked(memberKey: ByteArray): Boolean =
        people.byKey(memberKey.toBase64Url())?.marks?.blocked == true ||
            people.outsider(memberKey)?.removed == true
}

/** What [item] says, or null when it is not readable. */
internal fun contentOf(item: ChatItem): Content? = try {
    decodeContent(item.content)
} catch (unreadable: JSONException) {
    Log.w(TAG, "an item of chat ${item.chatId} is not readable", unreadable)
    null
}

// Votes, read marks, chat names and calls are not shown as messages: they are applied when
// the inbox is handled.
private fun shownMessage(item: ChatItem, sender: String): StoredMessage? {
    val content = contentOf(item)?.takeIf { it.isShown } ?: return null
    val body = StoredBody(content.at, content.kind, item.content.decodeToString())
    return StoredMessage(content.id, item.chatId, sender, body, MessageState.Delivered)
}
