package app.chirkut.ui.conversation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.messaging.Contact
import app.chirkut.messaging.otherPersonOf
import kotlinx.coroutines.launch

/**
 * Asks, then removes the person of another community this chat is with, and calls [onRemoved].
 * Null for any other chat: a member of the community is blocked or removed on their profile.
 */
@Composable
fun rememberRemoveContact(link: ChatLink, onRemoved: () -> Unit): (() -> Unit)? {
    val members = link.service.members
    val outsider by produceState<Contact?>(initialValue = null, link.chatId) {
        val person = link.service.otherPersonOf(link.chatId)
        value = person?.let { members.contact(it) }?.takeIf { it.home != null }
    }
    val scope = rememberCoroutineScope()
    var asking by remember { mutableStateOf(false) }
    val contact = outsider ?: return null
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
        confirmButton = {
            TextButton(onClick = onRemove) { Text(stringResource(R.string.contact_remove)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.people_cancel)) }
        }
    )
}
