package app.chirkut.ui

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.chirkut.R
import app.chirkut.media.startIfPossible
import app.chirkut.settings.AppSettings
import app.chirkut.settings.SettingsRepository
import app.chirkut.ui.start.rememberCommunity
import app.chirkut.ui.update.isInCall
import kotlinx.coroutines.launch

// Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, which Android has since version 14.
private const val LOCK_SCREEN_CALL_SWITCH =
    "android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT"

/** Whether this Android has a switch that can keep calls off the lock screen. */
val phoneHasLockScreenCallSwitch: Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE

/** Opens the switch for calls over the lock screen, or else the app's own page. */
fun openLockScreenCallSettings(context: Context) {
    val page = Uri.fromParts("package", context.packageName, null)
    if (startIfPossible(context, Intent(LOCK_SCREEN_CALL_SWITCH, page))) return
    startIfPossible(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, page))
}

private fun blocksLockScreenCalls(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return false
    return !context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
}

/**
 * Asks, on a phone that keeps calls off the lock screen, to allow them there, until they are
 * allowed or the person says not now. It waits for the Autostart guide, so only one shows at a
 * time, and for the end of a call.
 */
@Composable
fun LockScreenCallGuide(settings: AppSettings, repository: SettingsRepository) {
    val context = LocalContext.current
    val community by rememberCommunity()
    var blocked by remember { mutableStateOf(blocksLockScreenCalls(context)) }
    // The person may come back from the phone's settings with the switch on, or still off.
    LifecycleResumeEffect(Unit) {
        blocked = blocksLockScreenCalls(context)
        onPauseOrDispose {}
    }
    val autostartFirst = phoneNeedsAutostart && !settings.autostartGuideShown
    if (settings.lockScreenCallGuideShown || autostartFirst || community == null) return
    if (isInCall() || !blocked) return
    val scope = rememberCoroutineScope()
    val notNow: () -> Unit = {
        scope.launch { repository.update { it.copy(lockScreenCallGuideShown = true) } }
    }
    AlertDialog(
        onDismissRequest = notNow,
        title = { Text(stringResource(R.string.phone_lock_screen_calls)) },
        text = { Text(stringResource(R.string.phone_lock_screen_calls_text)) },
        dismissButton = {
            TextButton(onClick = notNow) { Text(stringResource(R.string.phone_autostart_later)) }
        },
        confirmButton = {
            Button(
                onClick = { openLockScreenCallSettings(context) },
                shape = MaterialTheme.shapes.medium
            ) { Text(stringResource(R.string.phone_autostart_open)) }
        }
    )
}
