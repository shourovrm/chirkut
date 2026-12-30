package app.chirkut.ui.settings

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.CommunityService
import app.chirkut.ui.components.LossButton
import app.chirkut.ui.components.PageRow
import app.chirkut.ui.components.RowLabel
import app.chirkut.ui.start.rememberCommunity
import app.chirkut.ui.start.rememberCommunityService
import app.chirkut.ui.start.rememberToasting

/** All that is left to do with a community that was deleted: take it off this phone. */
@Composable
internal fun RemoveFromPhoneRow(onRemoved: () -> Unit) {
    val service = rememberCommunityService()
    val community by rememberCommunity()
    val name = community?.name ?: return
    var asking by rememberSaveable { mutableStateOf(false) }
    PageRow(
        RowLabel(R.string.community_remove, R.drawable.ic_delete, loss = true),
        onClick = { asking = true }
    )
    if (!asking) return
    RemoveFromPhoneDialog(service, name) { removed ->
        asking = false
        if (removed) onRemoved()
    }
}

/**
 * Asks before the deleted community called [name] and its chats go from this phone. [onClose]
 * hears whether they went.
 */
@Composable
internal fun RemoveFromPhoneDialog(
    service: CommunityService,
    name: String,
    onClose: (removed: Boolean) -> Unit
) {
    val perform = rememberToasting()
    AlertDialog(
        onDismissRequest = { onClose(false) },
        title = { Text(stringResource(R.string.community_remove_title, name)) },
        text = { Text(stringResource(R.string.community_remove_text)) },
        confirmButton = {
            LossButton(R.string.people_remove) {
                perform {
                    service.removeFromPhone()
                    onClose(true)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { onClose(false) }) {
                Text(stringResource(R.string.settings_cancel))
            }
        }
    )
}
