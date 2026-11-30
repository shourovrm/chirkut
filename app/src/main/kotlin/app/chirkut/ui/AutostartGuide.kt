package app.chirkut.ui

import android.content.ComponentName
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.media.startIfPossible
import app.chirkut.settings.AppSettings
import app.chirkut.settings.SettingsRepository
import app.chirkut.ui.start.rememberCommunity
import kotlinx.coroutines.launch

private val xiaomiBrands = listOf("xiaomi", "redmi", "poco")

// Xiaomi's own list of the apps that may start in the background.
private val autostartList = ComponentName(
    "com.miui.securitycenter",
    "com.miui.permcenter.autostart.AutoStartManagementActivity"
)

/** Xiaomi phones keep an app that was closed from being woken until Autostart is on for it. */
val phoneNeedsAutostart: Boolean = Build.MANUFACTURER.lowercase() in xiaomiBrands

/** Opens the Autostart list, or the app's own page where the phone has no such list. */
fun openAutostartSettings(context: Context) {
    if (startIfPossible(context, Intent().setComponent(autostartList))) return
    val page = Uri.fromParts("package", context.packageName, null)
    startIfPossible(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, page))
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
