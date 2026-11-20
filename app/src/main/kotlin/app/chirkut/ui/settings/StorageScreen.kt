package app.chirkut.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.settings.CleanupAge
import app.chirkut.ui.theme.Spacing

/** Deletes downloaded photos and files older than the chosen age, after one question. */
@Composable
fun StorageScreen(nav: SettingsNav, actions: PhoneActions) {
    var olderThan by rememberSaveable { mutableStateOf(CleanupAge.ThirtyDays) }
    var confirming by rememberSaveable { mutableStateOf(false) }
    SettingsPage(R.string.settings_storage, nav.back) {
        SectionHeader(R.string.settings_section_downloads)
        ChoiceRow(
            R.string.settings_older_than,
            Choice(CleanupAge.entries, olderThan) { olderThan = it }
        )
        Button(
            onClick = { confirming = true },
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.dp16),
            shape = MaterialTheme.shapes.medium
        ) {
            Text(stringResource(R.string.settings_delete_old))
        }
    }
    if (confirming) {
        val request = ConfirmRequest(
            title = stringResource(R.string.settings_delete_old_title),
            confirmLabel = R.string.settings_delete,
            onConfirm = {
                actions.onDeleteDownloads(olderThan)
                confirming = false
            }
        )
        ConfirmDialog(request, onDismiss = { confirming = false })
    }
}
