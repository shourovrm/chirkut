package app.chirkut.ui.chats

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.chirkut.community.JoinedCommunity
import app.chirkut.messaging.ChatService
import app.chirkut.storage.ChatKind
import app.chirkut.storage.ChatListRow

/** The Announcements row: its last notice, its time and how many are unread. */
class AnnouncementsLine(val lastLine: String, val time: String, val unread: Int)

class ChatListContent(val announcements: AnnouncementsLine, val chats: List<ChatListItem>)

/** A chat and the community it is in. */
class CommunityChat(val community: JoinedCommunity, val item: ChatListItem)

/** The chats and the Announcements row of one community. */
class CommunityChats(val community: JoinedCommunity, val content: ChatListContent)

/** The chats of [communities], each list on its own. A community still waited for has none. */
@Composable
fun rememberCommunityChats(communities: List<JoinedCommunity>): List<CommunityChats> {
    val lists = mutableListOf<CommunityChats>()
    for (community in communities) {
        val chats = community.chats ?: continue
        key(community.record.id) {
            lists += CommunityChats(community, rememberChatListContent(chats))
        }
    }
    return lists
}

/** The chats of all the lists as one, the one used last on top. */
fun List<CommunityChats>.merged(): List<CommunityChat> =
    flatMap { list -> list.content.chats.map { CommunityChat(list.community, it) } }
        .sortedByDescending { it.item.lastAt }

/** What the list shows of one community: the chats its ChatService stores. */
@Composable
private fun rememberChatListContent(service: ChatService): ChatListContent {
    // One query for as long as the list is open. A new one at each redraw would answer, which
    // redraws the list, without end.
    val rows by remember(service) { service.chatList() }.collectAsState(initial = emptyList())
    return liveContent(rows)
}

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
    val chats = rows.filter { it.kind != ChatKind.Announcements && !it.isEmptyOneToOne() }
        .map { ChatListItem(it.id, it.toSummary(context), it.last.lastAt ?: 0) }
    return ChatListContent(line, chats)
}

// A chat with one person, or with oneself, is listed once a message is in it, as in other
// messengers: opening a chat with someone does not put an empty chat in either list. The chat
// itself still opens.
private fun ChatListRow.isEmptyOneToOne(): Boolean =
    (kind == ChatKind.Person || kind == ChatKind.Self) && last.lastAt == null
