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
import app.chirkut.sample.ChatSummary
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.theme.Spacing

data class ChatBarActions(
    val onBack: () -> Unit,
    val onVideoCall: () -> Unit,
    val onCall: () -> Unit,
    val onDisappearing: () -> Unit,
    // Null for a chat that cannot take more people.
    val onAddPeople: (() -> Unit)? = null
)

class SelectionActions(
    val onClose: () -> Unit,
    val onReply: () -> Unit,
    val onCopy: () -> Unit,
    val onShare: () -> Unit,
    val onDelete: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatTopBar(chat: ChatSummary, memberCount: Int?, actions: ChatBarActions) {
    TopAppBar(
        title = { ChatTitle(chat, memberCount) },
        navigationIcon = {
            BarIconButton(R.drawable.ic_arrow_back, R.string.action_back, actions.onBack)
        },
        actions = {
            BarIconButton(R.drawable.ic_videocam, R.string.action_video_call, actions.onVideoCall)
            BarIconButton(R.drawable.ic_call, R.string.action_call, actions.onCall)
            ChatMenu(actions)
        }
    )
}

@Composable
private fun ChatTitle(chat: ChatSummary, memberCount: Int?) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        Avatar(chat.initials, chat.colorIndex)
        Column {
            Text(
                text = chat.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (memberCount != null) MemberCount(memberCount)
        }
    }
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
    Box {
        BarIconButton(R.drawable.ic_more_vert, R.string.action_more, onClick = { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.conversation_disappearing_title)) },
                onClick = {
                    open = false
                    actions.onDisappearing()
                }
            )
            actions.onAddPeople?.let { addPeople ->
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.conversation_add_people)) },
                    onClick = {
                        open = false
                        addPeople()
                    }
                )
            }
        }
    }
}

/** Replaces the chat bar while messages are selected. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectionTopBar(
    count: Int,
    actions: SelectionActions,
    // Null unless a photo or a video is selected.
    onSaveToGallery: (() -> Unit)? = null
) {
    TopAppBar(
        title = { Text(count.toString()) },
        navigationIcon = {
            BarIconButton(R.drawable.ic_close, R.string.conversation_close, actions.onClose)
        },
        actions = {
            BarIconButton(R.drawable.ic_reply, R.string.conversation_reply, actions.onReply)
            BarIconButton(R.drawable.ic_content_copy, R.string.conversation_copy, actions.onCopy)
            onSaveToGallery?.let {
                BarIconButton(R.drawable.ic_download, R.string.conversation_save_to_gallery, it)
            }
            BarIconButton(R.drawable.ic_share, R.string.conversation_share, actions.onShare)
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
