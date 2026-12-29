package app.chirkut.ui.chats

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.community.JoinedCommunity
import app.chirkut.sample.ChatSummary
import app.chirkut.ui.components.RowName
import app.chirkut.ui.components.Strip
import app.chirkut.ui.components.StripBar
import app.chirkut.ui.start.rememberCommunities
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing
import kotlinx.coroutines.launch

/**
 * The chats of the [listed] communities in one list. With more than one community each row
 * names its own. Opening a row shows its community first, because the screens behind it are
 * about the shown one.
 */
@Composable
fun ChatsScreen(
    listed: List<JoinedCommunity>,
    actions: ChatsActions,
    modifier: Modifier = Modifier
) {
    val communities = rememberCommunities()
    val several = listed.size > 1
    for (community in listed) key(community.record.id) { RefreshWhileShown(community.chats) }
    val lists = rememberCommunityChats(listed)
    LazyColumn(modifier) {
        item { CallsHiddenStrip(actions.onFixCalls) }
        items(listed.filter { it.record.home.moveNotice }) { moved -> MovedRow(moved, several) }
        items(lists) { list ->
            NoticeStrip(list, several) {
                communities.show(list.community.service)
                actions.onOpenAnnouncements()
            }
        }
        items(lists.merged()) { chat ->
            ChatRow(chat, several) {
                communities.show(chat.community.service)
                actions.onOpenChat(chat.item.openId)
            }
        }
    }
}

// Says once that the phone moved to the backup home; a tap clears it.
@Composable
private fun MovedRow(community: JoinedCommunity, several: Boolean) {
    val scope = rememberCoroutineScope()
    ListItem(
        headlineContent = { Text(stringResource(R.string.chats_moved_home)) },
        modifier = Modifier.clickable { scope.launch { community.service.homes.dismissNotice() } },
        supportingContent = if (several) ({ Text(community.record.name) }) else null
    )
}

@Composable
private fun CommunityName(community: JoinedCommunity) {
    Text(community.record.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

// The last notice of a community. It takes no room where nothing was posted.
@Composable
private fun NoticeStrip(list: CommunityChats, several: Boolean, onClick: () -> Unit) {
    val notice = list.content.notice ?: return
    val source = if (several) {
        list.community.record.name
    } else {
        stringResource(R.string.announcements)
    }
    StripBar(Strip(R.drawable.ic_campaign, notice.title, source), onClick) {
        UnreadBadge(notice.unread)
    }
}

@Composable
internal fun ChatRow(row: CommunityChat, several: Boolean, onClick: () -> Unit) {
    val chat = row.item.summary
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        overlineContent = if (several) ({ CommunityName(row.community) }) else null,
        headlineContent = { RowName(chat.name) },
        supportingContent = { LastLine(chat) },
        leadingContent = { ChatAvatar(chat, row.item.openId, row.community.service) },
        trailingContent = { TimeAndUnread(chat.time, chat.unread) }
    )
}

@Composable
private fun LastLine(chat: ChatSummary) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp4)
    ) {
        if (chat.lineIcon != null) {
            val missedCall = chat.lineIcon == R.drawable.ic_call_missed
            Icon(
                painter = painterResource(chat.lineIcon),
                contentDescription = null,
                modifier = Modifier.size(Sizes.inlineIcon),
                tint = if (missedCall) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
        Text(chat.lastLine, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TimeAndUnread(time: String, unread: Int) {
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(Spacing.dp4)
    ) {
        Text(time, style = MaterialTheme.typography.labelSmall)
        UnreadBadge(unread)
    }
}

@Composable
private fun UnreadBadge(count: Int) {
    if (count == 0) return
    Badge(
        containerColor = MaterialTheme.colorScheme.tertiary,
        contentColor = MaterialTheme.colorScheme.onTertiary
    ) {
        Text(count.toString())
    }
}
