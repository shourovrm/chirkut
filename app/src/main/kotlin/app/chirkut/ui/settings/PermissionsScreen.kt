package app.chirkut.ui.settings

import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.call.CallCenter
import app.chirkut.ui.call.LocalCallCenter
import app.chirkut.ui.openAppPage
import app.chirkut.ui.openAutostartSettings
import app.chirkut.ui.openBatteryRequest
import app.chirkut.ui.openLockScreenCallSettings
import app.chirkut.ui.openNotificationSettings
import app.chirkut.ui.phoneNeedsAutostart
import app.chirkut.ui.rememberCallReadiness
import app.chirkut.ui.theme.Spacing

/** Every setting that can keep a call from ringing here, what each is now, and a test ring. */
@Composable
fun PermissionsScreen(access: SettingsAccess, nav: SettingsNav) {
    val context = LocalContext.current
    val readiness = rememberCallReadiness()
    SettingsPage(R.string.settings_permissions, nav.back) {
        PermissionRow(R.string.settings_notifications, readiness.notifications) {
            openNotificationSettings(context)
        }
        PermissionRow(R.string.calls_on_lock_screen, readiness.lockScreen) {
            openLockScreenCallSettings(context)
        }
        if (phoneNeedsAutostart) AutostartRow()
        PermissionRow(R.string.calls_microphone, readiness.microphone) { openAppPage(context) }
        SilenceRows(access)
        BatteryRows(access, readiness.batteryUnrestricted)
        ValueRow(R.string.calls_more, value = null, onClick = { nav.open(CALLS_ROUTE) })
        LocalCallCenter.current?.let { RingThisPhone(it) }
    }
}

/** How a setting stands, and the button that changes it when it should be changed. */
private class Standing(
    @StringRes val value: Int,
    @DrawableRes val icon: Int,
    @StringRes val change: Int? = null
)

@Composable
private fun StandingRow(@StringRes label: Int, standing: Standing, onChange: () -> Unit) {
    val tint = when (standing.icon) {
        R.drawable.ic_check_circle_filled -> MaterialTheme.colorScheme.primary
        R.drawable.ic_error_filled -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    ListItem(
        headlineContent = { Text(stringResource(label)) },
        supportingContent = { Text(stringResource(standing.value)) },
        leadingContent = {
            Icon(painter = painterResource(standing.icon), contentDescription = null, tint = tint)
        },
        trailingContent = standing.change?.let { change ->
            {
                FilledTonalButton(onClick = onChange, shape = MaterialTheme.shapes.medium) {
                    Text(stringResource(change))
                }
            }
        }
    )
}

@Composable
private fun PermissionRow(@StringRes label: Int, allowed: Boolean, onAllow: () -> Unit) {
    val standing = if (allowed) {
        Standing(R.string.calls_allowed, R.drawable.ic_check_circle_filled)
    } else {
        Standing(R.string.calls_blocked, R.drawable.ic_error_filled, R.string.calls_allow)
    }
    StandingRow(label, standing, onAllow)
}

// Android lets no app read this switch, so the row does not claim to know it.
@Composable
private fun AutostartRow() {
    val context = LocalContext.current
    val unknown =
        Standing(R.string.calls_autostart_unknown, R.drawable.ic_help, R.string.calls_check)
    StandingRow(R.string.calls_autostart, unknown) { openAutostartSettings(context) }
}

// The settings of Chirkut itself that silence a call.
@Composable
private fun SilenceRows(access: SettingsAccess) {
    val settings = access.current
    if (!settings.notifyCalls) {
        RingRow(R.string.calls_ringing, rings = false) {
            access.change { it.copy(notifyCalls = true) }
        }
    }
    val ringsInQuietHours = !settings.quietHours || settings.ringInQuietHours
    RingRow(R.string.calls_in_quiet_hours, ringsInQuietHours) {
        access.change { it.copy(ringInQuietHours = true) }
    }
}

@Composable
private fun RingRow(@StringRes label: Int, rings: Boolean, onTurnOn: () -> Unit) {
    val standing = if (rings) {
        Standing(R.string.people_on, R.drawable.ic_check_circle_filled)
    } else {
        Standing(R.string.people_off, R.drawable.ic_error_filled, R.string.calls_turn_on)
    }
    StandingRow(label, standing, onTurnOn)
}

// What helps a call arrive on a phone that saves battery by closing apps.
@Composable
private fun BatteryRows(access: SettingsAccess, unrestricted: Boolean) {
    val context = LocalContext.current
    val standing = if (unrestricted) {
        Standing(R.string.calls_battery_unrestricted, R.drawable.ic_check_circle_filled)
    } else {
        Standing(R.string.calls_battery_limited, R.drawable.ic_help, R.string.calls_allow)
    }
    StandingRow(R.string.calls_battery, standing) { openBatteryRequest(context) }
    SwitchRow(R.string.calls_stay_connected, access.current.stayConnected) { on ->
        access.change { it.copy(stayConnected = on) }
        if (on && !unrestricted) openBatteryRequest(context)
    }
    Text(
        text = stringResource(R.string.calls_stay_connected_hint),
        modifier = Modifier.padding(horizontal = Spacing.dp16),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun RingThisPhone(center: CallCenter) {
    val activity = LocalActivity.current ?: return
    val hint = stringResource(R.string.calls_ring_phone_hint)
    Column(
        modifier = Modifier.padding(Spacing.dp16),
        verticalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        Button(
            onClick = {
                center.ringThisPhone()
                Toast.makeText(activity, hint, Toast.LENGTH_LONG).show()
                // An app that was open when the phone was locked shows over the lock even where
                // the phone hides calls. The test must not look better than a real call.
                activity.moveTaskToBack(true)
            },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium
        ) {
            Text(stringResource(R.string.calls_ring_phone))
        }
        Text(
            text = hint,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
