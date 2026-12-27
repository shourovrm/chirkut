package app.chirkut.ui.conversation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
    val onDisappearing: () -> Unit,
    val onReturnToCall: () -> Unit,
    // Null for a chat that cannot take more people.
    val onAddPeople: (() -> Unit)? = null,
    // Null for a sample chat, which has no skin to choose.
    val onChatSkin: (() -> Unit)? = null,
    // Null unless the chat is with a person of another community.
    val onRemoveContact: (() -> Unit)? = null,
    // Null unless the chat is with a guest whose pass is still open.
    val onEndGuestChat: (() -> Unit)? = null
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
        title = { ChatTitle(opened) },
        navigationIcon = {
            BarIconButton(R.drawable.ic_arrow_back, R.string.action_back, actions.onBack)
        },
        actions = {
            if (!opened.selfChat) {
                BarIconButton(R.drawable.ic_call, R.string.action_call, actions.onCall)
                BarIconButton(
                    R.drawable.ic_videocam,
                    R.string.action_video_call,
                    actions.onVideoCall
                )
            }
            ChatMenu(actions)
        }
    )
}

@Composable
private fun ChatTitle(opened: OpenChat) {
    Row(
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

@Composable
private fun ChatMenu(actions: ChatBarActions) {
    var open by remember { mutableStateOf(false) }
    // Each line with what it does; a line without an action is left out.
    val lines = listOf(
        R.string.conversation_disappearing_title to actions.onDisappearing,
        R.string.conversation_add_people to actions.onAddPeople,
        R.string.skin_chat_title to actions.onChatSkin,
        R.string.guest_end to actions.onEndGuestChat,
        R.string.contact_remove to actions.onRemoveContact
    )
    Box {
        BarIconButton(R.drawable.ic_more_vert, R.string.action_more, onClick = { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for ((label, action) in lines) {
                if (action == null) continue
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    onClick = {
                        open = false
                        action()
                    }
                )
            }
        }
    }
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
