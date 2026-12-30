package app.chirkut.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.AlertDialog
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
import app.chirkut.ui.components.ActionButton
import app.chirkut.ui.start.rememberCommunity
import app.chirkut.ui.update.isInCall
import kotlinx.coroutines.launch

// Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, which Android has since version 14.
private const val LOCK_SCREEN_CALL_SWITCH =
    "android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT"

/**
 * Opens Android's switch for calls over the lock screen while that is off, otherwise the
 * maker's own page where there is one, or else the app's own page.
 */
fun openLockScreenCallSettings(context: Context) {
    val brand = lockScreenBrand
    if (brand == null || androidBlocksLockScreenCalls(context)) {
        val page = Uri.fromParts("package", context.packageName, null)
        if (!startIfPossible(context, Intent(LOCK_SCREEN_CALL_SWITCH, page))) openAppPage(context)
    } else if (!opensPage(context, brand.settingsPage(context.packageName))) {
        openAppPage(context)
    }
}

/**
 * Asks, on a phone that keeps calls off the lock screen or does not say whether it does, to
 * allow them there, until they are known to be allowed or the person says not now. It waits for
 * the Autostart guide, so only one shows at a time, and for the end of a call.
 */
@Composable
fun LockScreenCallGuide(settings: AppSettings, repository: SettingsRepository) {
    val context = LocalContext.current
    val community by rememberCommunity()
    var access by remember { mutableStateOf(lockScreenAccess(context)) }
    // The person may come back from the phone's settings with the switch on, or still off.
    LifecycleResumeEffect(Unit) {
        access = lockScreenAccess(context)
        onPauseOrDispose {}
    }
    val autostartFirst = phoneNeedsAutostart && !settings.autostartGuideShown
    if (settings.lockScreenCallGuideShown || autostartFirst || community == null) return
    if (isInCall() || access == LockScreenAccess.Allowed) return
    val scope = rememberCoroutineScope()
    val notNow: () -> Unit = {
        scope.launch { repository.update { it.copy(lockScreenCallGuideShown = true) } }
    }
    AlertDialog(
        onDismissRequest = notNow,
        title = { Text(stringResource(R.string.phone_lock_screen_calls)) },
        text = { Text(stringResource(guideText(context))) },
        dismissButton = {
            TextButton(onClick = notNow) { Text(stringResource(R.string.phone_autostart_later)) }
        },
        confirmButton = {
            ActionButton(R.string.phone_autostart_open) { openLockScreenCallSettings(context) }
        }
    )
}

// Android's own switch comes first: the maker's switches do nothing while it is off.
private fun guideText(context: Context): Int {
    val brand = lockScreenBrand
    return if (brand == null || androidBlocksLockScreenCalls(context)) {
        R.string.phone_lock_screen_calls_text
    } else {
        brand.hint
    }
}
