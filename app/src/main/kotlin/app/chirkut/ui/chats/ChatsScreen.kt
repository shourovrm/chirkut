package app.chirkut.ui.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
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
        communityStrips(listed) { community, route ->
            communities.show(community.service)
            actions.onOpenRoute(route)
        }
        items(lists) { list ->
            NoticeStrip(list, several) {
                communities.show(list.community.service)
                actions.onOpenAnnouncements()
            }
        }
        items(lists.merged()) { chat ->
            val press = pressOf(chat.item.openId, actions.selection) {
                communities.show(chat.community.service)
                actions.onOpenChat(chat.item.openId)
            }
            ChatEntry(chat, several, press)
        }
    }
}

// Holding a row starts selecting; while chats are selected a tap picks instead of opening.
private fun pressOf(id: String, selection: ChatSelection, open: () -> Unit) = ChatPress(
    onClick = { if (selection.active) selection.toggle(id) else open() },
    onLongClick = { selection.toggle(id) },
    selected = id in selection.ids
)

/** What pressing a chat row does, and whether it is picked. */
private class ChatPress(
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)? = null,
    val selected: Boolean = false
)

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
    ChatEntry(row, several, ChatPress(onClick))
}

@Composable
private fun ChatEntry(row: CommunityChat, several: Boolean, press: ChatPress) {
    val chat = row.item.summary
    val colors = MaterialTheme.colorScheme
    ListItem(
        modifier = Modifier.combinedClickable(
            onClick = press.onClick,
            onLongClick = press.onLongClick
        ),
        colors = ListItemDefaults.colors(
            containerColor = if (press.selected) colors.primaryContainer else colors.surface
        ),
        overlineContent = if (several) ({ CommunityName(row.community) }) else null,
        headlineContent = { RowName(chat.name) },
        supportingContent = { LastLine(chat) },
        leadingContent = {
            if (press.selected) {
                SelectedMark()
            } else {
                ChatAvatar(chat, row.item.openId, row.community.service)
            }
        },
        trailingContent = { TimeAndUnread(chat.time, chat.unread) }
    )
}

@Composable
private fun SelectedMark() {
    Box(
        modifier = Modifier
            .size(Sizes.avatar)
            .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_check),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary
        )
    }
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
