package app.chirkut.ui.conversation

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.Spacing

/** The link question, the file actions and the delete question, when one is showing. */
@Composable
fun ConversationDialogs(state: ConversationState) {
    state.linkToOpen?.let { address ->
        LinkDialog(address, onDismiss = { state.linkToOpen = null })
    }
    state.fileToOpen?.let { name ->
        FileSheet(name, onDismiss = { state.fileToOpen = null })
    }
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
private fun LinkDialog(address: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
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
                    openLink(context, address)
                    onDismiss()
                },
                shape = MaterialTheme.shapes.medium
            ) {
                Text(stringResource(R.string.conversation_open))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FileSheet(name: String, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = name,
            modifier = Modifier.padding(horizontal = Spacing.dp16),
            style = MaterialTheme.typography.titleMedium
        )
        FileAction(R.string.conversation_open_with)
        FileAction(R.string.conversation_save_to_phone)
        FileAction(R.string.conversation_share)
    }
}

// These three do nothing yet: opening, saving and sharing a file need the file itself.
@Composable
private fun FileAction(@StringRes label: Int) {
    ListItem(
        headlineContent = { Text(stringResource(label)) },
        modifier = Modifier.clickable(onClick = {}),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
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
