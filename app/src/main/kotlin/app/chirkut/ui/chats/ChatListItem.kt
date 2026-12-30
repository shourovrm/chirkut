package app.chirkut.ui.chats

import app.chirkut.sample.ChatSummary
import app.chirkut.storage.ChatListRow

/**
 * A chat row of the list: openId is what the conversation route is given, lastAt is the time
 * of the last message, or 0 when there is none, and row is the stored chat behind it.
 */
class ChatListItem(
    val openId: String,
    val summary: ChatSummary,
    val lastAt: Long,
    val row: ChatListRow
)
