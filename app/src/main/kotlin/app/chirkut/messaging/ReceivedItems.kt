package app.chirkut.messaging

import android.util.Log
import app.chirkut.community.ContactCode
import app.chirkut.storage.ChatKind
import app.chirkut.storage.MessageState
import app.chirkut.storage.StoredVote
import org.json.JSONException

private const val TAG = "ChatReceiving"
private const val TYPE_ANNOUNCEMENTS = "announcements"
private const val SHORT_KEY = 6

/** Applies the items Messenger.collect returned: votes, reactions, read marks, names, skins. */
class ReceivedItems(
    private val storage: ChatStorage,
    private val ownKey: String,
    private val members: CommunityMembers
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
            is ReadBody -> seenUpTo(item, content.upTo)
            is ReceivedBody -> receivedUpTo(item, content.upTo)
            is DeleteBody -> deleteUnseen(item, content.targets)
            is ChatInfoBody, is SkinBody, is ContactBody -> changeChat(item, content)
            is NoticeBody -> dropUnlessAdmin(item, content)
            is ReactionBody -> storage.saveReaction(item.chatId, sender, content)
            else -> Unit
        }
    }

    // What the chat is called, how it looks and who it is with.
    private suspend fun changeChat(item: ChatItem, content: Content) {
        val fromAdmin = members.isAdmin(item.senderKey)
        when (content) {
            is ChatInfoBody -> rename(item, content, fromAdmin)
            is SkinBody -> storage.saveSkin(item.chatId, content, fromAdmin)
            is ContactBody -> keepContact(item, content)
            else -> Unit
        }
    }

    // A member's phone got the messages up to upTo; own messages get two ticks once every
    // other member's phone has them.
    private suspend fun receivedUpTo(item: ChatItem, upTo: String) {
        val sentAt = storage.messages.byId(upTo)?.body?.sentAt ?: return
        storage.members.received(item.chatId, item.senderKey.toHex(), sentAt)
        storage.messages.markReceivedByAll(item.chatId, ownKey)
    }

    // A member has seen the messages up to upTo; own messages are read once everyone has.
    private suspend fun seenUpTo(item: ChatItem, upTo: String) {
        val sentAt = storage.messages.byId(upTo)?.body?.sentAt ?: return
        storage.members.read(item.chatId, item.senderKey.toHex(), sentAt)
        storage.messages.markReceivedByAll(item.chatId, ownKey)
        storage.messages.markSeenByAll(item.chatId, ownKey)
    }

    // Only the author can take a message back, and only from a phone that has not shown it.
    private suspend fun deleteUnseen(item: ChatItem, targets: List<String>) {
        val author = item.senderKey.toHex()
        for (id in targets) {
            val message = storage.messages.byId(id) ?: continue
            val unseen = message.state == MessageState.Delivered
            if (message.senderKey == author && unseen) storage.messages.delete(id)
        }
    }

    // Only admins may post notices, so a notice from anyone else is removed again.
    private suspend fun dropUnlessAdmin(item: ChatItem, notice: NoticeBody) {
        if (!members.isAdmin(item.senderKey)) storage.messages.delete(notice.id)
    }

    // Any member of the chat may name it; only an admin may make it the announcements chat.
    private suspend fun rename(item: ChatItem, info: ChatInfoBody, fromAdmin: Boolean) {
        val announcements = info.type == TYPE_ANNOUNCEMENTS && fromAdmin
        val kind = if (announcements) ChatKind.Announcements else ChatKind.Group
        storage.chats.setInfo(item.chatId, info.title, kind)
    }

    // Someone in another community says who they are and where to answer. Only their own code
    // counts, and a member of this community is known already.
    private suspend fun keepContact(item: ChatItem, content: ContactBody) {
        if (!ContactCode.isContactCode(content.code)) {
            Log.w(TAG, "a contact code in chat " + item.chatId + " is not readable")
            return
        }
        val code = ContactCode.parse(content.code)
        val known = members.contact(item.senderKey)
        val isMember = known != null && known.home == null
        if (isMember || !code.key.contentEquals(item.senderKey)) return
        members.saveOutsider(code)
        // The chat may have come before the name. A group keeps its own.
        if (storage.members.keys(item.chatId).size == 2) {
            storage.chats.setInfo(item.chatId, code.name, ChatKind.Person)
        }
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
