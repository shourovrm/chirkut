package app.chirkut.ui.conversation

import app.chirkut.storage.CallHistoryEntry

/** One row of an open chat: a message, or a call with the person. */
sealed interface ChatRow {
    val key: String
    val at: Long
}

class MessageRow(val message: ChatMessage) : ChatRow {
    override val key = message.id
    override val at = message.sentAt
}

class CallRow(val call: CallHistoryEntry) : ChatRow {
    override val key = "call-" + call.id
    override val at = call.timing.startedAtMillis
}

/** The messages and the calls of a chat in the order they happened, oldest first. */
fun chatRows(messages: List<ChatMessage>, calls: List<CallHistoryEntry>): List<ChatRow> =
    (messages.map { MessageRow(it) } + calls.map { CallRow(it) }).sortedBy { it.at }
