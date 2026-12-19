package app.chirkut.ui.chats

import app.chirkut.sample.ChatSummary

/**
 * A chat row of the list: openId is what the conversation route is given, and lastAt is the
 * time of the last message, or 0 when there is none.
 */
class ChatListItem(val openId: String, val summary: ChatSummary, val lastAt: Long)
