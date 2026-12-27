package app.chirkut.ui.conversation

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.PopupProperties
import app.chirkut.R
import kotlinx.coroutines.launch

/** What can be done with the one selected message, as words beside it. */
@Composable
fun MessageMenu(message: ChatMessage, state: ConversationState) {
    if (state.selectedIds != setOf(message.id)) return
    // Asked for here, because the menu is gone before the phone answers.
    val saveToGallery = rememberSaveToGallery(state)
    DropdownMenu(
        expanded = state.menuFor == message.id,
        onDismissRequest = { state.menuFor = null },
        // Not focusable, so that a reaction or the bar on top takes the first tap.
        properties = PopupProperties(focusable = false),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        MenuLines(message.content.copyText(), state) {
            state.menuFor = null
            saveToGallery()
        }
    }
}

@Composable
private fun MenuLines(text: String, state: ConversationState, onSaveToGallery: () -> Unit) {
    val context = LocalContext.current
    val media = state.selectedMedia().firstOrNull()
    MenuLine(R.drawable.ic_reply, R.string.conversation_reply, state::replyToSelected)
    if (text.isNotEmpty()) {
        MenuLine(R.drawable.ic_content_copy, R.string.conversation_copy) {
            copyToClipboard(context, text)
            state.clearSelection()
        }
    }
    if (media != null) {
        MenuLine(
            R.drawable.ic_download,
            R.string.conversation_save_to_gallery,
            onSaveToGallery
        )
    }
    if (media != null || text.isNotEmpty()) {
        MenuLine(R.drawable.ic_share, R.string.conversation_share) {
            state.clearSelection()
            state.share(context, media, text)
        }
    }
    state.selectedOwnMessage()?.let { id ->
        MenuLine(R.drawable.ic_info, R.string.conversation_info) {
            state.infoFor = id
            state.clearSelection()
        }
    }
}

private fun ConversationState.share(context: Context, media: MessageContent?, text: String) {
    if (media == null) shareText(context, text) else scope.launch { shareMedia(context, media) }
}

@Composable
private fun MenuLine(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(stringResource(label)) },
        onClick = onClick,
        leadingIcon = { Icon(painter = painterResource(icon), contentDescription = null) }
    )
}
