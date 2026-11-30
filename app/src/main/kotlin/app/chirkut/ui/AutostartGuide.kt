package app.chirkut.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.media.startIfPossible
import app.chirkut.settings.AppSettings
import app.chirkut.settings.SettingsRepository
import app.chirkut.ui.start.rememberCommunity
import kotlinx.coroutines.launch

private const val TAG = "AutostartGuide"

private val brandsWithAutostart = setOf(
    "xiaomi", "redmi", "poco",
    "vivo", "iqoo",
    "oppo", "realme", "oneplus",
    "huawei", "honor",
    "tecno", "infinix", "itel"
)

// The makers' own lists of the apps that may start in the background. Their names are not
// documented and change between versions, so each is tried until one opens.
private val autostartLists = listOf(
    ComponentName(
        "com.miui.securitycenter",
        "com.miui.permcenter.autostart.AutoStartManagementActivity"
    ),
    ComponentName(
        "com.vivo.permissionmanager",
        "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"
    ),
    ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"),
    ComponentName(
        "com.coloros.safecenter",
        "com.coloros.safecenter.permission.startup.StartupAppListActivity"
    ),
    ComponentName(
        "com.coloros.safecenter",
        "com.coloros.safecenter.startupapp.StartupAppListActivity"
    ),
    ComponentName(
        "com.oneplus.security",
        "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity"
    ),
    ComponentName(
        "com.huawei.systemmanager",
        "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
    ),
    ComponentName(
        "com.hihonor.systemmanager",
        "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
    ),
    ComponentName("com.transsion.phonemaster", "com.cyin.himgr.autostart.AutoStartActivity")
)

/** These phones can keep an app that was closed from being woken until Autostart is on. */
val phoneNeedsAutostart: Boolean =
    Build.MANUFACTURER.lowercase() in brandsWithAutostart ||
        Build.BRAND.lowercase() in brandsWithAutostart

/** Opens the Autostart list, or the app's own page where no such list can be opened. */
fun openAutostartSettings(context: Context) {
    if (autostartLists.any { opens(context, it) }) return
    val page = Uri.fromParts("package", context.packageName, null)
    startIfPossible(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, page))
}

// Some makers have the list but let no other app open it.
private fun opens(context: Context, list: ComponentName): Boolean = try {
    startIfPossible(context, Intent().setComponent(list))
} catch (refused: SecurityException) {
    Log.w(TAG, "the phone does not let the app open its Autostart list", refused)
    false
}

/** Asks once, on a phone that needs it, to turn Autostart on. An app cannot do it itself. */
@Composable
fun AutostartGuide(settings: AppSettings, repository: SettingsRepository) {
    val community by rememberCommunity()
    if (!phoneNeedsAutostart || settings.autostartGuideShown || community == null) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val done: () -> Unit = {
        scope.launch { repository.update { it.copy(autostartGuideShown = true) } }
    }
    AlertDialog(
        onDismissRequest = done,
        title = { Text(stringResource(R.string.phone_autostart_title)) },
        text = { Text(stringResource(R.string.phone_autostart_text)) },
        dismissButton = {
            TextButton(onClick = done) { Text(stringResource(R.string.phone_autostart_later)) }
        },
        confirmButton = {
            Button(
                onClick = {
                    openAutostartSettings(context)
                    done()
                },
                shape = MaterialTheme.shapes.medium
            ) { Text(stringResource(R.string.phone_autostart_open)) }
        }
    )
}
