package app.chirkut.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.appearance.rememberUnlock
import app.chirkut.community.OwnedServer
import app.chirkut.ui.components.ActionButton
import app.chirkut.ui.components.PageRow
import app.chirkut.ui.components.RowLabel
import app.chirkut.ui.components.RowValue
import app.chirkut.ui.start.rememberCopyOwnerCode
import app.chirkut.ui.start.rememberOwnedServers
import app.chirkut.ui.theme.Spacing

/** One row for each home the person owns that [isWanted] picks. */
@Composable
fun OwnerCodeRows(isWanted: (OwnedServer) -> Boolean) {
    val servers = rememberOwnedServers()
    val owned by produceState(emptyList<OwnedServer>()) { value = servers.all() }
    for (home in owned.filter(isWanted)) OwnerCodeRow(home)
}

/** Shows the owner code of [home] after the screen lock. */
@Composable
private fun OwnerCodeRow(home: OwnedServer) {
    // Not saveable, so that the code is asked for again when Android rebuilds the screen.
    var shown by remember { mutableStateOf(false) }
    val unlock = rememberUnlock { shown = true }
    PageRow(RowLabel(R.string.settings_show_owner_code, R.drawable.ic_key), onClick = unlock) {
        RowValue(home.origin.removePrefix("https://"))
    }
    if (shown) OwnerCodeDialog(home.ownerCode, onDismiss = { shown = false })
}

@Composable
private fun OwnerCodeDialog(ownerCode: String, onDismiss: () -> Unit) {
    val copyOwnerCode = rememberCopyOwnerCode()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.home_owner_code)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.dp8)) {
                Text(ownerCode, style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.home_owner_code_hint))
            }
        },
        confirmButton = {
            ActionButton(R.string.home_copy_code) { copyOwnerCode(ownerCode) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_close)) }
        }
    )
}
