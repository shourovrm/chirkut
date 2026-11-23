package app.chirkut.messaging

import android.util.Log
import app.chirkut.storage.ChatKind
import app.chirkut.storage.StoredReceipt
import org.json.JSONException

private const val TAG = "ChatReceipts"
private const val SHORT_KEY = 6

private enum class Progress { Seen, Received, Waiting }

private fun progressOf(receipt: StoredReceipt?, sentAt: Long?): Progress = when {
    receipt == null || sentAt == null -> Progress.Waiting
    receipt.readUpTo >= sentAt -> Progress.Seen
    receipt.receivedUpTo >= sentAt -> Progress.Received
    else -> Progress.Waiting
}

/** Who in the chat has seen an own message, whose phone has it, and who has neither yet. */
class MessageInfo(val seen: List<String>, val received: List<String>, val waiting: List<String>)

/** Tells the others of the chat that this member has seen their messages up to upTo. */
suspend fun ChatService.sendReadMark(chatId: String, upTo: String) =
    send(chatId, ReadBody(newId(), System.currentTimeMillis(), upTo))

/**
 * Sends one received mark per chat, for the newest message others wrote among the items.
 * The announcements chat sends none: every member is in it, so the marks would flood the
 * mailboxes.
 */
internal suspend fun ChatService.sendReceivedMarks(items: List<ChatItem>) {
    val newest = LinkedHashMap<String, String>()
    for (item in items) {
        val fromOthers = item.senderKey.toHex() != ownKey
        val content = if (fromOthers) shownContent(item) else null
        if (content != null) newest[item.chatId] = content.id
    }
    for ((chatId, upTo) in newest) {
        if (storage.chats.chat(chatId)?.kind == ChatKind.Announcements) continue
        send(chatId, ReceivedBody(newId(), System.currentTimeMillis(), upTo))
    }
}

private fun shownContent(item: ChatItem): Content? = try {
    decodeContent(item.content).takeIf { it.isShown }
} catch (e: JSONException) {
    Log.w(TAG, "an item of chat " + item.chatId + " is not readable", e)
    null
}

/**
 * Removes own messages here and asks the others' phones to remove them too. A phone that
 * has already shown a message keeps it.
 */
suspend fun ChatService.deleteForEveryone(chatId: String, ids: List<String>) {
    for (id in ids) storage.messages.delete(id)
    send(chatId, DeleteBody(newId(), System.currentTimeMillis(), ids))
}

/** Sorts the other members of the chat by how far they have got with an own message. */
suspend fun ChatService.messageInfo(chatId: String, messageId: String): MessageInfo {
    val sentAt = storage.messages.byId(messageId)?.body?.sentAt
    val receipts = storage.members.receipts(chatId).associateBy { it.memberKey }
    val seen = mutableListOf<String>()
    val received = mutableListOf<String>()
    val waiting = mutableListOf<String>()
    for (key in storage.members.keys(chatId).filter { it != ownKey }) {
        val name = nameOf(key) ?: key.take(SHORT_KEY)
        when (progressOf(receipts[key], sentAt)) {
            Progress.Seen -> seen += name
            Progress.Received -> received += name
            Progress.Waiting -> waiting += name
        }
    }
    return MessageInfo(seen, received, waiting)
}
