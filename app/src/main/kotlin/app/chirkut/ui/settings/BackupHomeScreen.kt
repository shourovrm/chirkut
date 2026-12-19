package app.chirkut.ui.settings

import android.util.Log
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.BackupState
import app.chirkut.community.CommunityException
import app.chirkut.community.SetupLink
import app.chirkut.ui.start.rememberCommunity
import app.chirkut.ui.start.rememberCommunityService
import app.chirkut.ui.theme.Spacing
import kotlinx.coroutines.launch

/** An admin adds a second home that keeps a copy of the community. */
@Composable
fun BackupHomeScreen(nav: SettingsNav) {
    val service = rememberCommunityService()
    val community by rememberCommunity()
    val scope = rememberCoroutineScope()
    var waiting by remember { mutableStateOf(false) }
    var link by remember { mutableStateOf("") }
    var problem by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(community?.home?.backupAddress) {
        waiting = service.backup.status().state == BackupState.Waiting
    }
    SettingsPage(R.string.settings_backup_home, nav.back) {
        Column(Modifier.padding(Spacing.dp16)) {
            val added = community?.home?.backupAddress != null
            when {
                added -> Text(stringResource(R.string.backup_added))
                waiting -> Text(stringResource(R.string.backup_waiting))
                else -> {
                    Text(stringResource(R.string.backup_intro))
                    OutlinedTextField(
                        value = link,
                        onValueChange = { link = it },
                        label = { Text(stringResource(R.string.backup_link_label)) },
                        modifier = Modifier.padding(vertical = Spacing.dp16)
                    )
                    Button(onClick = {
                        scope.launch {
                            problem = addBackup(service.backup::add, link)
                            waiting = problem == null
                        }
                    }) { Text(stringResource(R.string.backup_add)) }
                }
            }
            problem?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
        }
    }
}

// Returns the message to show when the link or the request failed, null when it went through.
private suspend fun addBackup(add: suspend (SetupLink) -> Unit, text: String): Int? {
    val setup = try {
        SetupLink.parse(text)
    } catch (notALink: IllegalArgumentException) {
        Log.w("BackupHomeScreen", "Not a setup link", notALink)
        return R.string.backup_bad_link
    }
    return try {
        add(setup)
        null
    } catch (failed: CommunityException) {
        failed.problem.message
    }
}
