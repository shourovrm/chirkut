package app.chirkut.ui.components

import androidx.annotation.StringRes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import app.chirkut.R

/** Asks for a name. [answer] gets the text that was saved, or null when the person cancelled. */
@Composable
fun NameDialog(current: String, @StringRes hint: Int?, answer: (String?) -> Unit) {
    var name by rememberSaveable { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = { answer(null) },
        title = { Text(stringResource(R.string.people_edit_name)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                supportingText = hint?.let { { Text(stringResource(it)) } },
                singleLine = true
            )
        },
        confirmButton = { ActionButton(R.string.people_save) { answer(name.trim()) } },
        dismissButton = {
            TextButton(onClick = { answer(null) }) { Text(stringResource(R.string.people_cancel)) }
        }
    )
}
