package app.chirkut.ui.chats

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import app.chirkut.messaging.ChatService
import app.chirkut.sample.SampleData
import app.chirkut.storage.ChatKind
import app.chirkut.storage.ChatListRow

/** The Announcements row: its last notice, its time and how many are unread. */
class AnnouncementsLine(val lastLine: String, val time: String, val unread: Int)

class ChatListContent(val announcements: AnnouncementsLine, val chats: List<ChatListItem>)

/** What the Chats tab lists: the real chats when a ChatService exists, otherwise the samples. */
@Composable
fun rememberChatListContent(service: ChatService?): ChatListContent {
    if (service == null) return sampleContent()
    val rows by service.chatList().collectAsState(initial = emptyList())
    return liveContent(rows)
}

private fun sampleContent() = ChatListContent(
    AnnouncementsLine(SampleData.LATEST_NOTICE, SampleData.LATEST_NOTICE_TIME, unread = 1),
    ChatList.all.map { ChatListItem(it.name, it) }
)

@Composable
private fun liveContent(rows: List<ChatListRow>): ChatListContent {
    val context = LocalContext.current
    val announcements = rows.firstOrNull { it.kind == ChatKind.Announcements }
    val last = announcements?.toSummary(context)
    val line = AnnouncementsLine(
        last?.lastLine.orEmpty(),
        last?.time.orEmpty(),
        unread = announcements?.facts?.unread ?: 0
    )
    val chats = rows.filter { it.kind != ChatKind.Announcements }
        .map { ChatListItem(it.id, it.toSummary(context)) }
    return ChatListContent(line, chats)
}
