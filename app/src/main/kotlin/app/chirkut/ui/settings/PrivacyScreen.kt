package app.chirkut.ui.settings

import androidx.compose.runtime.Composable
import app.chirkut.R
import app.chirkut.settings.LockAfter
import app.chirkut.settings.ProfileVisibility

@Composable
fun PrivacyScreen(access: SettingsAccess, nav: SettingsNav, actions: PeopleActions) {
    SettingsPage(R.string.settings_privacy, nav.back) {
        LockRows(access)
        VisibilityRows(access, actions)
    }
}

@Composable
private fun LockRows(access: SettingsAccess) {
    val settings = access.current
    SwitchRow(R.string.settings_app_lock, settings.appLock) { on ->
        access.change { it.copy(appLock = on) }
    }
    ChoiceRow(
        R.string.settings_lock_after,
        Choice(LockAfter.entries, settings.lockAfter) { picked ->
            access.change { it.copy(lockAfter = picked) }
        }
    )
    SwitchRow(R.string.settings_block_screenshots, settings.blockScreenshots) { on ->
        access.change { it.copy(blockScreenshots = on) }
    }
}

@Composable
private fun VisibilityRows(access: SettingsAccess, actions: PeopleActions) {
    val settings = access.current
    ChoiceRow(
        R.string.settings_who_sees_profile,
        Choice(ProfileVisibility.entries, settings.profileVisibility) { picked ->
            access.change { it.copy(profileVisibility = picked) }
        }
    )
    ValueRow(R.string.settings_my_security_code, value = null, onClick = actions.onOpenSecurityCode)
    ValueRow(R.string.settings_blocked, value = null, onClick = actions.onOpenBlocked)
    SwitchRow(R.string.settings_security_alerts, settings.securityCodeAlerts) { on ->
        access.change { it.copy(securityCodeAlerts = on) }
    }
}
