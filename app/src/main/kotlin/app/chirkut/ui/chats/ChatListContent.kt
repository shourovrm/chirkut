package app.chirkut.ui.chats

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.chirkut.community.JoinedCommunity
import app.chirkut.messaging.ChatService
import app.chirkut.storage.CallHistoryDao
import app.chirkut.storage.ChatKind
import app.chirkut.storage.ChatListRow

/** The last notice of a community and how many are unread. */
class LastNotice(val title: String, val unread: Int)

/** [notice] is null in a community where nothing was posted. */
class ChatListContent(val notice: LastNotice?, val chats: List<ChatListItem>)

/** A chat and the community it is in. */
class CommunityChat(val community: JoinedCommunity, val item: ChatListItem)

/** The chats and the last notice of one community. */
class CommunityChats(val community: JoinedCommunity, val content: ChatListContent)

/** The chats of [communities], each list on its own. A community still waited for has none. */
@Composable
fun rememberCommunityChats(communities: List<JoinedCommunity>): List<CommunityChats> {
    val lists = mutableListOf<CommunityChats>()
    for (community in communities) {
        val chats = community.chats ?: continue
        key(community.record.id) {
            val history = community.service.database.callHistory()
            lists += CommunityChats(community, rememberChatListContent(chats, history))
        }
    }
    return lists
}

/** The chats of all the lists as one, the one used last on top. */
fun List<CommunityChats>.merged(): List<CommunityChat> =
    flatMap { list -> list.content.chats.map { CommunityChat(list.community, it) } }
        .sortedByDescending { it.item.lastAt }

/** What the list shows of one community: the chats its ChatService stores, and the calls. */
@Composable
private fun rememberChatListContent(
    service: ChatService,
    history: CallHistoryDao
): ChatListContent {
    // One query for as long as the list is open. A new one at each redraw would answer, which
    // redraws the list, without end.
    val rows by remember(service) { service.chatList() }.collectAsState(initial = emptyList())
    val calls by remember(history) { history.observeAll() }.collectAsState(initial = emptyList())
    val callsByPerson = remember(calls) { calls.groupBy { it.who.memberKey } }
    val context = LocalContext.current
    // A chat with one person, or with oneself, is listed once a message or a call is in it, as
    // in other messengers: opening a chat with someone does not put an empty chat in either
    // list. The chat itself still opens.
    val items = rows.filter { it.kind != ChatKind.Announcements }
        .map { it.toItem(context, callsByPerson[it.facts.personKey].orEmpty()) to it.kind }
        .filter { (item, kind) -> item.lastAt > 0 || kind == ChatKind.Group }
        .map { (item, _) -> item }
    return ChatListContent(lastNotice(rows, context), items)
}

private fun lastNotice(rows: List<ChatListRow>, context: Context): LastNotice? {
    val announcements = rows.firstOrNull { it.kind == ChatKind.Announcements } ?: return null
    val title = announcements.toSummary(context).lastLine
    return if (title.isEmpty()) null else LastNotice(title, announcements.facts.unread)
}
