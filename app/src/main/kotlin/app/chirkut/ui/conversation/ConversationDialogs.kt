package app.chirkut.ui.conversation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.R

/** The attach sheets, and the questions and sheets about messages, when one is showing. */
@Composable
fun ConversationDialogs(state: ConversationState) {
    AttachSheets(state)
    state.linkToOpen?.let { address -> LinkDialog(address, state) }
    state.fileToOpen?.let { content -> FileSheet(content, state) }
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
            Button(
                onClick = {
                    if (!openLink(context, address)) state.notice = R.string.media_no_app
                    onDismiss()
                },
                shape = MaterialTheme.shapes.medium
            ) {
                Text(stringResource(R.string.conversation_open))
            }
        }
    )
}

// Delete for everyone shows only when it can still reach someone who has not seen it.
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
                if (forEveryone) {
                    TextButton(onClick = {
                        state.deleteForEveryone()
                        close()
                    }) { Text(stringResource(R.string.conversation_delete_for_everyone)) }
                }
                TextButton(onClick = {
                    state.deleteForMe()
                    close()
                }) { Text(stringResource(R.string.conversation_delete_for_me)) }
                TextButton(onClick = close) { Text(stringResource(R.string.conversation_cancel)) }
            }
        }
    )
}
