package app.chirkut

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.chirkut.appearance.AppliedSettings
import app.chirkut.appearance.LockGate
import app.chirkut.appearance.setScreenSecurity
import app.chirkut.call.CurrentCall
import app.chirkut.call.IncomingCallNotification
import app.chirkut.settings.SettingsRepository
import app.chirkut.ui.AutostartGuide
import app.chirkut.ui.ChirkutApp
import app.chirkut.ui.PendingOpen
import app.chirkut.ui.call.LocalCallCenter
import app.chirkut.ui.openTargetOf
import app.chirkut.ui.share.PendingShare
import app.chirkut.ui.share.sharedItemOf

class MainActivity : ComponentActivity() {
    private val app get() = application as ChirkutApplication
    private val callNotification by lazy { IncomingCallNotification(applicationContext) }

    override fun onStart() {
        super.onStart()
        app.onScreen.value = true
        // On screen, the app's own ringing screen replaces the call notification.
        callNotification.cancel()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        sharedItemOf(intent)?.let { PendingShare.item = it }
        openTargetOf(intent)?.let { PendingOpen.target.value = it }
    }

    override fun onStop() {
        app.onScreen.value = false
        // Off screen, a call that is still ringing needs its notification to be seen.
        val ringing = app.callCenter.current.value as? CurrentCall.Ringing
        ringing?.let { callNotification.show(it.party, it.video) }
        super.onStop()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        sharedItemOf(intent)?.let { PendingShare.item = it }
        // A screen that is made again, as after a rotation, still has the intent it started with.
        if (savedInstanceState == null) {
            openTargetOf(intent)?.let { PendingOpen.target.value = it }
        }
        setContent {
            AskToNotify()
            val repository = remember { SettingsRepository(app.database.settings()) }
            // Nothing is drawn until the saved settings are known, so the app never
            // flashes the wrong theme or opens unlocked when App lock is on.
            val saved by repository.settings.collectAsState(initial = null)
            val settings = saved ?: return@setContent
            SideEffect { setScreenSecurity(this, settings.blockScreenshots) }
            AppliedSettings(settings) {
                LockGate(settings) {
                    CompositionLocalProvider(LocalCallCenter provides app.callCenter) {
                        Surface {
                            ChirkutApp()
                            AutostartGuide(settings, repository)
                        }
                    }
                }
            }
        }
    }
}

// Without the permission messages arrive silently in the app; nothing else needs to change.
@Composable
private fun AskToNotify() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(RequestPermission()) {}
    LaunchedEffect(Unit) {
        val granted = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
