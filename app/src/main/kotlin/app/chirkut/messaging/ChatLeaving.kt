package app.chirkut.messaging

import android.util.Log
import app.chirkut.community.Delivery
import app.chirkut.community.ServerException
import app.chirkut.storage.ChatKind
import app.chirkut.storage.StoredReceipt

private const val TAG = "ChatLeaving"

/**
 * Leaves a group and removes it from this phone. Nobody can take themself out of an encrypted
 * group, so the others are told and one of them does it. Throws as Messenger.send does.
 */
suspend fun ChatService.leaveGroup(chatId: String) {
    val staying = storage.members.keys(chatId) - ownKey
    val remover = removerOf(staying, storage.members.receipts(chatId))
    val farewell = LeaveBody(newId(), System.currentTimeMillis(), remover)
    session.messenger.send(chatId, encodeContent(farewell), Delivery.Quiet)
    storage.forget(chatId)
}

/**
 * Who of those [staying] takes a leaver out: the one whose phone got the latest message, as
 * that phone is the most likely to be on. Empty when nobody stays.
 */
internal fun removerOf(staying: List<String>, receipts: List<StoredReceipt>): String {
    val latest = receipts.filter { it.memberKey in staying }.maxByOrNull { it.receivedUpTo }
    return latest?.memberKey ?: staying.minOrNull().orEmpty()
}

/** Takes the people out of their groups who wrote that they leave and named this member. */
internal suspend fun ChatService.takeOutLeavers(items: List<ChatItem>) {
    for (item in items) {
        val farewell = contentOf(item) as? LeaveBody ?: continue
        if (farewell.remover == ownKey) takeOut(item.chatId, item.senderKey)
    }
}

private suspend fun ChatService.takeOut(chatId: String, leaver: ByteArray) {
    val isGroup = storage.chats.chat(chatId)?.kind == ChatKind.Group
    if (!isGroup || leaver.toHex() !in storage.members.keys(chatId)) return
    try {
        session.messenger.removeMembers(chatId, listOf(leaver))
    } catch (e: ServerException) {
        Log.w(TAG, "a person who left was not taken out of the group on every phone", e)
    }
}
