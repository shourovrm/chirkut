package app.chirkut.ui.chats

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.storage.ChatKind
import app.chirkut.ui.components.LeaveDialog
import app.chirkut.ui.components.LossButton

/**
 * Asks before the [chosen] chats go: about each group on its own, because it is left, then
 * about the others at once. [answer] gets the chats to delete, none when the person cancels.
 */
@Composable
internal fun DeleteQuestion(chosen: List<CommunityChat>, answer: (List<CommunityChat>) -> Unit) {
    if (chosen.isEmpty()) return
    val group = chosen.firstOrNull { it.item.row.kind == ChatKind.Group }
    if (group == null) {
        DeleteDialog(chosen, answer)
        return
    }
    LeaveDialog(group.item.row.title, R.string.group_leave_effect) { confirmed ->
        answer(if (confirmed) listOf(group) else emptyList())
    }
}

@Composable
private fun DeleteDialog(chosen: List<CommunityChat>, answer: (List<CommunityChat>) -> Unit) {
    // Only a chat with one other person is asked about by name.
    val person = chosen.singleOrNull()?.item?.row?.takeIf { it.kind == ChatKind.Person }
    val count = chosen.size
    val title = if (person != null) {
        stringResource(R.string.chats_delete_title, person.title)
    } else {
        pluralStringResource(R.plurals.chats_delete_several_title, count, count)
    }
    val effect = if (person != null) {
        stringResource(R.string.chats_delete_effect, person.title)
    } else {
        pluralStringResource(R.plurals.chats_delete_several_effect, count)
    }
    AlertDialog(
        onDismissRequest = { answer(emptyList()) },
        title = { Text(title) },
        text = { Text(effect) },
        confirmButton = { LossButton(R.string.conversation_delete) { answer(chosen) } },
        dismissButton = {
            TextButton(onClick = { answer(emptyList()) }) {
                Text(stringResource(R.string.settings_cancel))
            }
        }
    )
}
