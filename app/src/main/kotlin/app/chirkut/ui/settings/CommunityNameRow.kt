package app.chirkut.ui.settings

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.Problem
import app.chirkut.ui.start.attempt
import app.chirkut.ui.start.rememberCommunityService
import kotlinx.coroutines.launch

// The server refuses a longer name.
private const val NAME_MAX_CHARS = 100

/** Shows the name of the community, and lets the member who started it change it. */
@Composable
fun CommunityNameRow(name: String) {
    var editing by rememberSaveable { mutableStateOf(false) }
    ValueRow(R.string.settings_community_name, name, onClick = { editing = true })
    if (editing) CommunityNameDialog(name, onDismiss = { editing = false })
}

@Composable
private fun CommunityNameDialog(current: String, onDismiss: () -> Unit) {
    val service = rememberCommunityService()
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf(current) }
    var busy by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<Problem?>(null) }
    val save: () -> Unit = {
        scope.launch {
            busy = true
            problem = attempt { service.rename(name.trim()) }
            busy = false
            if (problem == null) onDismiss()
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_community_name)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(NAME_MAX_CHARS) },
                supportingText = { Text(stringResource(hint(problem))) },
                isError = problem != null,
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = save, enabled = !busy && name.isNotBlank()) {
                Text(stringResource(R.string.people_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_cancel)) }
        }
    )
}

private fun hint(problem: Problem?): Int = when (problem) {
    null -> R.string.settings_community_name_hint
    Problem.UpdateNeeded -> R.string.settings_rename_update_needed
    else -> problem.message
}
