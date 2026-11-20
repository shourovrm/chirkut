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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.sample.ChatSummary
import app.chirkut.sample.SampleData
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.components.IconBlock
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

@Composable
fun ChatsScreen(actions: ChatsActions, modifier: Modifier = Modifier) {
    LazyColumn(modifier) {
        item { AnnouncementsRow(actions.onOpenAnnouncements) }
        items(SampleData.chats) { chat ->
            ChatRow(chat, onClick = { actions.onOpenChat(chat.name) })
        }
    }
}

@Composable
private fun AnnouncementsRow(onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = { Text(stringResource(R.string.announcements)) },
        supportingContent = { Text(SampleData.LATEST_NOTICE, maxLines = 1) },
        leadingContent = { IconBlock(R.drawable.ic_campaign) },
        trailingContent = { TimeAndUnread(SampleData.LATEST_NOTICE_TIME, unread = 1) }
    )
}

@Composable
private fun ChatRow(chat: ChatSummary, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = { Text(chat.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = { LastLine(chat) },
        leadingContent = { Avatar(chat.initials, chat.colorIndex) },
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
        if (unread > 0) {
            Badge(
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary
            ) {
                Text(unread.toString())
            }
        }
    }
}
