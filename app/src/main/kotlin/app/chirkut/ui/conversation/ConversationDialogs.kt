package app.chirkut.ui.conversation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.components.ActionButton
import app.chirkut.ui.components.LossButton

/** The attach sheets, and the questions and sheets about messages, when one is showing. */
@Composable
fun ConversationDialogs(state: ConversationState) {
    AttachSheets(state)
    state.linkToOpen?.let { address -> LinkDialog(address, state) }
    state.fileToOpen?.let { content -> FileSheet(content, state) }
    state.mediaToOpen?.let { content -> OpenedMedia(content, state) }
    if (state.confirmingDelete) DeleteDialog(state)
    state.infoFor?.let { messageId -> MessageInfoSheet(messageId, state) }
}

@Composable
private fun LinkDialog(address: String, state: ConversationState) {
    val context = LocalContext.current
    val onDismiss = { state.linkToOpen = null }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.conversation_open_link)) },
        text = { Text(address) },
        dismissButton = {
            Row {
                TextButton(
                    onClick = {
                        copyToClipboard(context, address)
                        onDismiss()
                    }
                ) {
                    Text(stringResource(R.string.conversation_copy))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.conversation_cancel))
                }
            }
        },
        confirmButton = {
            ActionButton(R.string.conversation_open) {
                if (!openLink(context, address)) state.notice = R.string.media_no_app
                onDismiss()
            }
        }
    )
}

// Delete for everyone shows only when it can still reach someone who has not seen it. It is
// then the action, and Delete for me the lesser choice.
@Composable
private fun DeleteDialog(state: ConversationState) {
    val forEveryone = state.canDeleteForEveryone
    val close = { state.confirmingDelete = false }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(stringResource(R.string.conversation_delete_title)) },
        text = if (forEveryone) {
            { Text(stringResource(R.string.conversation_delete_unseen)) }
        } else {
            null
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                val deleteForMe = {
                    state.deleteForMe()
                    close()
                }
                if (forEveryone) {
                    LossButton(R.string.conversation_delete_for_everyone) {
                        state.deleteForEveryone()
                        close()
                    }
                    TextButton(onClick = deleteForMe) {
                        Text(stringResource(R.string.conversation_delete_for_me))
                    }
                } else {
                    LossButton(R.string.conversation_delete_for_me, deleteForMe)
                }
                TextButton(onClick = close) { Text(stringResource(R.string.conversation_cancel)) }
            }
        }
    )
}
