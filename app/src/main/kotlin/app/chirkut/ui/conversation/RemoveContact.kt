package app.chirkut.ui.conversation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.Contact
import app.chirkut.ui.components.LossButton
import kotlinx.coroutines.launch

/**
 * Asks, then removes this person of another community and calls [onRemoved]. Null for anyone
 * else: a member of the community is blocked or removed instead.
 */
@Composable
fun rememberRemoveContact(person: Contact?, onRemoved: () -> Unit): (() -> Unit)? {
    val members = ChatServices.current?.members
    val contact = person?.takeIf { it.home != null }
    val scope = rememberCoroutineScope()
    var asking by remember { mutableStateOf(false) }
    if (members == null || contact == null) return null
    if (asking) {
        RemoveContactDialog(
            name = contact.name,
            onRemove = {
                asking = false
                scope.launch {
                    members.removeOutsider(contact.key)
                    onRemoved()
                }
            },
            onDismiss = { asking = false }
        )
    }
    return { asking = true }
}

@Composable
private fun RemoveContactDialog(name: String, onRemove: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.contact_remove_title, name)) },
        text = { Text(stringResource(R.string.people_block_body)) },
        confirmButton = { LossButton(R.string.contact_remove, onRemove) },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.people_cancel)) }
        }
    )
}
