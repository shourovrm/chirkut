package app.chirkut.messaging

import app.chirkut.community.Session
import app.chirkut.media.FileVault
import app.chirkut.storage.ChatKind
import app.chirkut.storage.ChatListRow
import app.chirkut.storage.StoredGoing
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

private const val TYPE_GROUP = "group"
private const val TYPE_ANNOUNCEMENTS = "announcements"

/**
 * The chats of this member: lists them, starts them, sends and receives. The screens use
 * this and never the Messenger or the tables directly. onCall gets the call setup items.
 */
class ChatService(
    val storage: ChatStorage,
    internal val session: Session,
    val members: CommunityMembers,
    val vault: FileVault,
    onCall: suspend (ByteArray, CallBody) -> Unit = { _, _ -> }
) {
    val ownKey: String = session.self.publicKey.toHex()
    private val outbox = ChatOutbox(storage.messages, session.messenger, ownKey)
    private val mailbox = ChatRefresh(storage, ReceivedItems(storage, ownKey, members, onCall))

    fun chatList(): Flow<List<ChatListRow>> = storage.chats.observeList(ownKey)

    fun conversation(chatId: String): Flow<Conversation> {
        val messages = storage.messages.observe(chatId)
        val votes = storage.votes.observe(chatId)
        return combine(messages, votes) { shown, cast -> Conversation(shown, cast) }
    }

    /** The ids of the notices with an event that this member marked Going. */
    fun goingNotices(): Flow<Set<String>> = storage.votes.observeGoing().map { it.toSet() }

    suspend fun setGoing(noticeId: String, going: Boolean) {
        if (going) {
            storage.votes.addGoing(StoredGoing(noticeId))
        } else {
            storage.votes.removeGoing(noticeId)
        }
    }

    suspend fun send(chatId: String, content: Content) {
        if (storage.chats.chat(chatId)?.kind == ChatKind.Self) {
            outbox.keep(chatId, content)
        } else {
            outbox.send(chatId, content)
        }
    }

    /**
     * Starts an encrypted chat with the contacts and names it for them. Throws
     * IllegalStateException when a member has no key package left, and ServerException
     * when the server cannot be reached.
     */
    suspend fun startChat(title: String, kind: ChatKind, contacts: List<Contact>): String {
        val chatId = newId()
        session.messenger.startChat(chatId, contacts.map { it.key })
        storage.chats.setInfo(chatId, title, kind)
        if (kind != ChatKind.Person) {
            val type = if (kind == ChatKind.Announcements) TYPE_ANNOUNCEMENTS else TYPE_GROUP
            send(chatId, ChatInfoBody(newId(), System.currentTimeMillis(), title, type))
        }
        return chatId
    }

    /**
     * Marks what the others wrote in the chat as seen here. Returns the newest of their
     * messages when it was not seen before, for sendReadMark; otherwise null.
     */
    suspend fun markSeen(chatId: String): String? {
        storage.messages.markSeen(chatId, ownKey)
        val latest = storage.messages.latestFromOthers(chatId, ownKey)
        val lastRead = storage.chats.chat(chatId)?.settings?.lastReadId
        if (latest == null || latest.id == lastRead) return null
        storage.chats.setLastRead(chatId, latest.id)
        return latest.id
    }

    suspend fun setDisappear(chatId: String, millis: Long) =
        storage.chats.setDisappear(chatId, millis)

    /** Deletes a message on this phone only. */
    suspend fun deleteMessage(messageId: String) = storage.messages.delete(messageId)

    suspend fun refresh() = mailbox.visit()

    /** Stores what the community loop read from the mailbox. */
    suspend fun received(items: List<ChatItem>) {
        mailbox.apply(items)
        sendReceivedMarks(items)
    }
}
