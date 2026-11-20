package app.chirkut.messaging

import android.util.Log
import app.chirkut.storage.ChatKind
import app.chirkut.storage.StoredVote
import org.json.JSONException

private const val TAG = "ChatReceiving"
private const val TYPE_ANNOUNCEMENTS = "announcements"
private const val SHORT_KEY = 6

/** Applies the items Messenger.collect returned: votes, read marks, notices, names, calls. */
class ReceivedItems(
    private val storage: ChatStorage,
    private val ownKey: String,
    private val members: CommunityMembers,
    private val onCall: suspend (ByteArray, CallBody) -> Unit
) {
    suspend fun apply(items: List<ChatItem>) {
        for (item in items) {
            val content = try {
                decodeContent(item.content)
            } catch (e: JSONException) {
                Log.w(TAG, "an item of chat " + item.chatId + " is not readable", e)
                continue
            }
            apply(item, content)
        }
    }

    private suspend fun apply(item: ChatItem, content: Content) {
        val sender = item.senderKey.toHex()
        when (content) {
            is VoteBody -> storage.votes.save(
                StoredVote(content.poll, sender, item.chatId, content.option, content.at)
            )
            is ReadBody -> storage.messages.markRead(item.chatId, ownKey, content.upTo)
            is ChatInfoBody -> rename(item, content)
            is NoticeBody -> dropUnlessAdmin(item, content)
            is CallBody -> onCall(item.senderKey, content)
            else -> Unit
        }
    }

    // Only admins may post notices, so a notice from anyone else is removed again.
    private suspend fun dropUnlessAdmin(item: ChatItem, notice: NoticeBody) {
        if (!members.isAdmin(item.senderKey)) storage.messages.delete(notice.id)
    }

    // Any member of the chat may name it; only an admin may make it the announcements chat.
    private suspend fun rename(item: ChatItem, info: ChatInfoBody) {
        val announcements = info.type == TYPE_ANNOUNCEMENTS && members.isAdmin(item.senderKey)
        val kind = if (announcements) ChatKind.Announcements else ChatKind.Group
        storage.chats.setInfo(item.chatId, info.title, kind)
    }

    /** Names the chats that arrived by welcome from their members: a person or a group. */
    suspend fun nameNewChats() {
        for (chatId in storage.chats.untitled()) {
            val others = storage.members.keys(chatId).filter { it != ownKey }
            val names = others.map { nameOrKey(it) }
            val kind = if (others.size == 1) ChatKind.Person else ChatKind.Group
            storage.chats.setInfo(chatId, names.joinToString(), kind)
        }
    }

    private suspend fun nameOrKey(memberKey: String): String =
        members.contact(memberKey.hexToBytes())?.name ?: memberKey.take(SHORT_KEY)
}
