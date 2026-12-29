package app.chirkut.ui.settings

import android.media.RingtoneManager
import androidx.compose.runtime.Composable
import app.chirkut.R
import app.chirkut.settings.NotificationContent
import app.chirkut.ui.components.RowDivider

/** What makes a notification, how it sounds and looks, and the hours without sound. */
@Composable
fun NotificationsScreen(access: SettingsAccess, nav: SettingsNav) {
    SettingsPage(R.string.settings_notifications, nav.back) {
        KindRows(access)
        RowDivider()
        LookRows(access)
        RowDivider()
        QuietHoursRows(access)
    }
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
}

@Composable
private fun LookRows(access: SettingsAccess) {
    val settings = access.current
    ToneRow(
        R.string.settings_sound,
        Tone(settings.notificationSound, RingtoneManager.TYPE_NOTIFICATION) { picked ->
            access.change { it.copy(notificationSound = picked) }
        }
    )
    ChoiceRow(
        R.string.settings_show_in_notification,
        Choice(NotificationContent.entries, settings.notificationContent) { picked ->
            access.change { it.copy(notificationContent = picked) }
        }
    )
}

@Composable
private fun QuietHoursRows(access: SettingsAccess) {
    val settings = access.current
    SwitchRow(R.string.settings_quiet_hours, settings.quietHours) { on ->
        access.change { it.copy(quietHours = on) }
    }
    if (!settings.quietHours) return
    TimeRow(R.string.settings_quiet_from, settings.quietFrom) { time ->
        access.change { it.copy(quietFrom = time) }
    }
    TimeRow(R.string.settings_quiet_until, settings.quietUntil) { time ->
        access.change { it.copy(quietUntil = time) }
    }
    SwitchRow(R.string.settings_calls_ring, settings.ringInQuietHours) { on ->
        access.change { it.copy(ringInQuietHours = on) }
    }
}
