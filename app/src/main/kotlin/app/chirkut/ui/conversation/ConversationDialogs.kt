package app.chirkut.ui.conversation

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.R

/** The link question, the file sheet and the delete question, when one is showing. */
@Composable
fun ConversationDialogs(state: ConversationState) {
    state.linkToOpen?.let { address -> LinkDialog(address, state) }
    state.fileToOpen?.let { content -> FileSheet(content, state) }
    if (state.confirmingDelete) {
        DeleteDialog(
            onConfirm = {
                state.deleteSelected()
                state.confirmingDelete = false
            },
            onDismiss = { state.confirmingDelete = false }
        )
    }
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

@Composable
private fun DeleteDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.conversation_delete_title)) },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.conversation_cancel))
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, shape = MaterialTheme.shapes.medium) {
                Text(stringResource(R.string.conversation_delete))
            }
        }
    )
}
