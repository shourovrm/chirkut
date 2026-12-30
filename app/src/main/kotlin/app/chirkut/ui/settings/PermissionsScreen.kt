package app.chirkut.ui.settings

import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import app.chirkut.R
import app.chirkut.call.CallCenter
import app.chirkut.ui.LockScreenAccess
import app.chirkut.ui.call.LocalCallCenter
import app.chirkut.ui.components.PageRow
import app.chirkut.ui.components.RowDivider
import app.chirkut.ui.components.RowLabel
import app.chirkut.ui.lockScreenBrand
import app.chirkut.ui.openAppPage
import app.chirkut.ui.openAutostartSettings
import app.chirkut.ui.openBatteryRequest
import app.chirkut.ui.openLockScreenCallSettings
import app.chirkut.ui.openNotificationSettings
import app.chirkut.ui.phoneNeedsAutostart
import app.chirkut.ui.rememberCallReadiness
import app.chirkut.ui.theme.Spacing

/** What the phone must allow for calls and messages to arrive, and a test ring. */
@Composable
fun PermissionsScreen(access: SettingsAccess, nav: SettingsNav) {
    val context = LocalContext.current
    val readiness = rememberCallReadiness()
    SettingsPage(R.string.settings_permissions, nav.back) {
        PermissionRow(
            RowLabel(R.string.settings_notifications, R.drawable.ic_notifications),
            readiness.notifications
        ) { openNotificationSettings(context) }
        LockScreenRow(readiness.lockScreen)
        if (phoneNeedsAutostart) AutostartRow()
        PermissionRow(
            RowLabel(R.string.calls_microphone, R.drawable.ic_mic),
            readiness.microphone
        ) { openAppPage(context) }
        PermissionRow(
            RowLabel(R.string.calls_background, R.drawable.ic_smartphone),
            readiness.batteryUnrestricted
        ) { openBatteryRequest(context) }
        RowDivider()
        StayConnectedRow(access, readiness.batteryUnrestricted)
        LocalCallCenter.current?.let { TestRingButton(it) }
    }
}

@Composable
private fun PermissionRow(label: RowLabel, allowed: Boolean, onAllow: () -> Unit) {
    PageRow(label, onClick = onAllow) {
        if (allowed) AllowedMark() else ChangeButton(R.string.calls_allow, onAllow)
    }
}

@Composable
private fun AllowedMark() {
    Icon(
        painter = painterResource(R.drawable.ic_check_circle_filled),
        contentDescription = stringResource(R.string.calls_allowed),
        tint = MaterialTheme.colorScheme.primary
    )
}

// A phone with switches of its own gets a line that names them, since Android's "allowed" says
// nothing about them.
@Composable
private fun LockScreenRow(access: LockScreenAccess) {
    val context = LocalContext.current
    val open = { openLockScreenCallSettings(context) }
    val hint = lockScreenBrand?.hint
    if (hint == null) {
        val label = RowLabel(R.string.calls_on_lock_screen, R.drawable.ic_lock)
        PermissionRow(label, access == LockScreenAccess.Allowed, open)
        return
    }
    ListItem(
        headlineContent = { Text(stringResource(R.string.calls_on_lock_screen)) },
        supportingContent = { Text(stringResource(hint)) },
        leadingContent = { Icon(painterResource(R.drawable.ic_lock), contentDescription = null) },
        trailingContent = {
            when (access) {
                LockScreenAccess.Allowed -> AllowedMark()
                LockScreenAccess.Blocked -> ChangeButton(R.string.calls_open, open)
                LockScreenAccess.Unknown -> ChangeButton(R.string.calls_check, open)
            }
        },
        modifier = Modifier.clickable { open() }
    )
}

// Android lets no app read this switch, so the row does not claim to know it.
@Composable
private fun AutostartRow() {
    val context = LocalContext.current
    val open = { openAutostartSettings(context) }
    PageRow(RowLabel(R.string.calls_autostart, R.drawable.ic_update), onClick = { open() }) {
        ChangeButton(R.string.calls_check) { open() }
    }
}

@Composable
private fun ChangeButton(@StringRes label: Int, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, shape = MaterialTheme.shapes.medium) {
        Text(stringResource(label))
    }
}

@Composable
private fun StayConnectedRow(access: SettingsAccess, unrestricted: Boolean) {
    val context = LocalContext.current
    val isOn = access.current.stayConnected
    ListItem(
        headlineContent = { Text(stringResource(R.string.calls_stay_connected)) },
        supportingContent = { Text(stringResource(R.string.calls_stay_connected_hint)) },
        trailingContent = { Switch(checked = isOn, onCheckedChange = null) },
        modifier = Modifier.toggleable(isOn, role = Role.Switch) { on ->
            access.change { it.copy(stayConnected = on) }
            if (on && !unrestricted) openBatteryRequest(context)
        }
    )
}

@Composable
private fun TestRingButton(center: CallCenter) {
    val activity = LocalActivity.current ?: return
    val hint = stringResource(R.string.calls_ring_phone_hint)
    FilledTonalButton(
        onClick = {
            center.ringThisPhone()
            Toast.makeText(activity, hint, Toast.LENGTH_LONG).show()
            // An app that was open when the phone was locked shows over the lock even where
            // the phone hides calls. The test must not look better than a real call.
            activity.moveTaskToBack(true)
        },
        modifier = Modifier.fillMaxWidth().padding(Spacing.dp16),
        shape = MaterialTheme.shapes.medium
    ) {
        Text(stringResource(R.string.calls_ring_phone))
    }
}
