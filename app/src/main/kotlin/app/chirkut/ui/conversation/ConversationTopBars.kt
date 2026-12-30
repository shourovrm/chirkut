package app.chirkut.ui.conversation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.ui.chats.ChatAvatar
import app.chirkut.ui.theme.Spacing

data class ChatBarActions(
    val onBack: () -> Unit,
    val onVideoCall: () -> Unit,
    val onCall: () -> Unit,
    val onReturnToCall: () -> Unit,
    // Null for a chat that has no page of its own.
    val onOpenPage: (() -> Unit)?
)

/** [onForward] is null in a sample chat, which has nothing to forward. */
class SelectionActions(
    val onClose: () -> Unit,
    val onForward: (() -> Unit)?,
    val onDelete: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatTopBar(opened: OpenChat, actions: ChatBarActions) {
    TopAppBar(
        title = { ChatTitle(opened, actions.onOpenPage) },
        navigationIcon = {
            BarIconButton(R.drawable.ic_arrow_back, R.string.action_back, actions.onBack)
        },
        actions = {
            if (!opened.selfChat && rememberDeletedCommunity() == null) {
                BarIconButton(R.drawable.ic_call, R.string.action_call, actions.onCall)
                BarIconButton(
                    R.drawable.ic_videocam,
                    R.string.action_video_call,
                    actions.onVideoCall
                )
            }
        }
    )
}

@Composable
private fun ChatTitle(opened: OpenChat, onOpenPage: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = onOpenPage != null) { onOpenPage?.invoke() }
            .padding(vertical = Spacing.dp4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        ChatAvatar(opened.chat, opened.link?.chatId)
        Column {
            Text(
                text = opened.chat.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            opened.note?.let { Note(it) } ?: opened.memberCount?.let { MemberCount(it) }
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun MemberCount(count: Int) {
    Text(
        text = pluralStringResource(R.plurals.conversation_members, count, count),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** Replaces the chat bar while messages are selected: what can be done with several at once. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectionTopBar(count: Int, actions: SelectionActions) {
    TopAppBar(
        title = { Text(count.toString()) },
        navigationIcon = {
            BarIconButton(R.drawable.ic_close, R.string.conversation_close, actions.onClose)
        },
        actions = {
            actions.onForward?.let {
                BarIconButton(R.drawable.ic_forward, R.string.conversation_forward, it)
            }
            IconButton(onClick = actions.onDelete) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = stringResource(R.string.conversation_delete),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    )
}

@Composable
internal fun BarIconButton(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(label)
        )
    }
}
