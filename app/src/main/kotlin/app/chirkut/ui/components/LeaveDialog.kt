package app.chirkut.ui.components

import androidx.annotation.StringRes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.chirkut.R

/** Asks before leaving the group or community called [name]. [effect] says what is lost. */
@Composable
fun LeaveDialog(name: String, @StringRes effect: Int, answer: (Boolean) -> Unit) {
    AlertDialog(
        onDismissRequest = { answer(false) },
        title = { Text(stringResource(R.string.settings_leave_title, name)) },
        text = { Text(stringResource(effect)) },
        confirmButton = { LossButton(R.string.settings_leave) { answer(true) } },
        dismissButton = {
            TextButton(onClick = { answer(false) }) {
                Text(stringResource(R.string.settings_cancel))
            }
        }
    )
}
