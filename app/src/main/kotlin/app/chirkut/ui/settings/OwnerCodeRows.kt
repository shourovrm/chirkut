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
import app.chirkut.ui.start.rememberCopyOwnerCode
import app.chirkut.ui.start.rememberOwnedServers
import app.chirkut.ui.theme.Spacing

/** One row for each home the person owns. Hidden on a phone that owns none. */
@Composable
fun OwnerCodeRows() {
    val servers = rememberOwnedServers()
    val owned by produceState(emptyList<OwnedServer>()) { value = servers.all() }
    for (home in owned) OwnerCodeRow(home)
}

/** Shows the owner code of [home] after the screen lock. */
@Composable
private fun OwnerCodeRow(home: OwnedServer) {
    // Not saveable, so that the code is asked for again when Android rebuilds the screen.
    var shown by remember { mutableStateOf(false) }
    val unlock = rememberUnlock { shown = true }
    ValueRow(
        R.string.settings_show_owner_code,
        home.origin.removePrefix("https://"),
        onClick = unlock
    )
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
            TextButton(onClick = { copyOwnerCode(ownerCode) }) {
                Text(stringResource(R.string.home_copy_code))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_close)) }
        }
    )
}
