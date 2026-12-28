package app.chirkut.ui

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.chirkut.community.isBatteryUnrestricted

/** What the phone allows Chirkut, of what an incoming call needs. */
class CallReadiness(
    val notifications: Boolean,
    val lockScreen: Boolean,
    val microphone: Boolean,
    // Advice only: calls still ring while the phone limits the battery, only less surely.
    val batteryUnrestricted: Boolean
) {
    val hiddenWhenLocked: Boolean get() = !notifications || !lockScreen
    val settingsToChange: Int get() = listOf(notifications, lockScreen, microphone).count { !it }
}

/** Read again each time the person comes back, perhaps from the phone's settings. */
@Composable
fun rememberCallReadiness(): CallReadiness {
    val context = LocalContext.current
    var readiness by remember { mutableStateOf(callReadiness(context)) }
    LifecycleResumeEffect(Unit) {
        readiness = callReadiness(context)
        onPauseOrDispose {}
    }
    return readiness
}

private fun callReadiness(context: Context) = CallReadiness(
    notifications = context.getSystemService(NotificationManager::class.java)
        .areNotificationsEnabled(),
    lockScreen = !blocksLockScreenCalls(context),
    microphone = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED,
    batteryUnrestricted = isBatteryUnrestricted(context)
)
