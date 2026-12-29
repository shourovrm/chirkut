package app.chirkut.ui.settings

import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.components.ActionButton
import app.chirkut.ui.components.LeaveDialog
import app.chirkut.ui.components.PageRow
import app.chirkut.ui.components.RowLabel
import app.chirkut.ui.people.ROUTE_ADMINS
import app.chirkut.ui.people.Roster
import app.chirkut.ui.start.attempt
import app.chirkut.ui.start.rememberCommunityService
import kotlinx.coroutines.launch

/** Leaves the shown community, after asking. Its only admin first has to name another one. */
@Composable
fun LeaveCommunityRow(name: String, roster: Roster, nav: SettingsNav) {
    val leave = rememberLeaving(onLeft = nav.toTabs)
    var asking by rememberSaveable { mutableStateOf(false) }
    PageRow(
        RowLabel(R.string.settings_leave, R.drawable.ic_logout, loss = true),
        onClick = { asking = true }
    )
    if (!asking) return
    val isAlone = roster.members.isEmpty()
    if (roster.viewerIsAdmin && roster.admins.size == 1 && !isAlone) {
        AdminNeededDialog { choose ->
            asking = false
            if (choose) nav.open(ROUTE_ADMINS)
        }
        return
    }
    val effect = if (isAlone) R.string.community_leave_alone else R.string.community_leave_effect
    LeaveDialog(name, effect) { confirmed ->
        asking = false
        if (confirmed) leave()
    }
}

@Composable
private fun rememberLeaving(onLeft: () -> Unit): () -> Unit {
    val service = rememberCommunityService()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return {
        scope.launch {
            val problem = attempt { service.leave() }
            if (problem == null) {
                onLeft()
            } else {
                Toast.makeText(context, problem.message, Toast.LENGTH_LONG).show()
            }
        }
    }
}

@Composable
private fun AdminNeededDialog(answer: (Boolean) -> Unit) {
    AlertDialog(
        onDismissRequest = { answer(false) },
        title = { Text(stringResource(R.string.community_admin_needed)) },
        confirmButton = { ActionButton(R.string.section_admins) { answer(true) } },
        dismissButton = {
            TextButton(onClick = { answer(false) }) {
                Text(stringResource(R.string.settings_cancel))
            }
        }
    )
}
