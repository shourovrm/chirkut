package app.chirkut.ui.settings

import androidx.compose.runtime.Composable
import app.chirkut.R
import app.chirkut.settings.LowData
import app.chirkut.settings.RemoveMediaAfter

/**
 * When to spend less data, and how long downloaded photos and files stay on the phone before
 * the app removes them.
 */
@Composable
fun StorageScreen(access: SettingsAccess, nav: SettingsNav) {
    val settings = access.current
    SettingsPage(R.string.settings_storage, nav.back) {
        ChoiceRow(
            R.string.settings_low_data,
            Choice(LowData.entries, settings.lowData) { picked ->
                access.change { it.copy(lowData = picked) }
            }
        )
        ChoiceRow(
            R.string.settings_remove_media_after,
            Choice(RemoveMediaAfter.entries, settings.removeMediaAfter) { picked ->
                access.change { it.copy(removeMediaAfter = picked) }
            }
        )
    }
}
