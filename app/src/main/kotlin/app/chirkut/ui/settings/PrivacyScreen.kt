package app.chirkut.ui.settings

import androidx.compose.runtime.Composable
import app.chirkut.R
import app.chirkut.settings.LockAfter
import app.chirkut.ui.people.ROUTE_BLOCKED
import app.chirkut.ui.people.rememberRoster

@Composable
fun PrivacyScreen(access: SettingsAccess, nav: SettingsNav) {
    val settings = access.current
    val blocked = rememberRoster().blocked.size
    SettingsPage(R.string.settings_privacy, nav.back) {
        SwitchRow(R.string.settings_app_lock, settings.appLock) { on ->
            access.change { it.copy(appLock = on) }
        }
        if (settings.appLock) {
            ChoiceRow(
                R.string.settings_lock_after,
                Choice(LockAfter.entries, settings.lockAfter) { picked ->
                    access.change { it.copy(lockAfter = picked) }
                }
            )
        }
        SwitchRow(R.string.settings_block_screenshots, settings.blockScreenshots) { on ->
            access.change { it.copy(blockScreenshots = on) }
        }
        ValueRow(R.string.settings_blocked, blocked.toString()) { nav.open(ROUTE_BLOCKED) }
    }
}
