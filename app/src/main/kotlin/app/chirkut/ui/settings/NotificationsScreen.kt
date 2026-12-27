package app.chirkut.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.settings.NotificationContent
import app.chirkut.ui.components.SectionHeader
import app.chirkut.ui.openAutostartSettings
import app.chirkut.ui.openLockScreenCallSettings
import app.chirkut.ui.phoneHasLockScreenCallSwitch
import app.chirkut.ui.phoneNeedsAutostart

@Composable
fun NotificationsScreen(access: SettingsAccess, nav: SettingsNav, actions: PhoneActions) {
    val settings = access.current
    SettingsPage(R.string.settings_notifications, nav.back) {
        KindRows(access)
        ValueRow(
            R.string.settings_sound,
            toneLabel(settings.notificationSound),
            actions.onPickNotificationSound
        )
        ChoiceRow(
            R.string.settings_show_in_notification,
            Choice(NotificationContent.entries, settings.notificationContent) { picked ->
                access.change { it.copy(notificationContent = picked) }
            }
        )
        QuietHoursRows(access)
        AutostartRow()
        LockScreenCallsRow()
    }
}

// Only for phones that hold back wake-ups until the person turns Autostart on.
@Composable
private fun AutostartRow() {
    if (!phoneNeedsAutostart) return
    val context = LocalContext.current
    ValueRow(R.string.phone_autostart_title, value = null) { openAutostartSettings(context) }
}

@Composable
private fun LockScreenCallsRow() {
    if (!phoneHasLockScreenCallSwitch) return
    val context = LocalContext.current
    ValueRow(R.string.phone_lock_screen_calls, value = null) { openLockScreenCallSettings(context) }
}

@Composable
private fun KindRows(access: SettingsAccess) {
    val settings = access.current
    SwitchRow(R.string.settings_messages, settings.notifyMessages) { on ->
        access.change { it.copy(notifyMessages = on) }
    }
    SwitchRow(R.string.settings_groups, settings.notifyGroups) { on ->
        access.change { it.copy(notifyGroups = on) }
    }
    SwitchRow(R.string.announcements, settings.notifyAnnouncements) { on ->
        access.change { it.copy(notifyAnnouncements = on) }
    }
    SwitchRow(R.string.settings_calls, settings.notifyCalls) { on ->
        access.change { it.copy(notifyCalls = on) }
    }
}

@Composable
private fun QuietHoursRows(access: SettingsAccess) {
    val settings = access.current
    SectionHeader(stringResource(R.string.settings_quiet_hours))
    SwitchRow(R.string.settings_quiet_hours, settings.quietHours) { on ->
        access.change { it.copy(quietHours = on) }
    }
    if (settings.quietHours) {
        TimeRow(R.string.settings_quiet_from, settings.quietFrom) { time ->
            access.change { it.copy(quietFrom = time) }
        }
        TimeRow(R.string.settings_quiet_until, settings.quietUntil) { time ->
            access.change { it.copy(quietUntil = time) }
        }
    }
    SwitchRow(R.string.settings_calls_ring, settings.ringInQuietHours) { on ->
        access.change { it.copy(ringInQuietHours = on) }
    }
}
