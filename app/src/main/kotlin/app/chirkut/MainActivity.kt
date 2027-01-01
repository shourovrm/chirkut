package app.chirkut

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import app.chirkut.appearance.AppliedSettings
import app.chirkut.appearance.LockGate
import app.chirkut.appearance.setScreenSecurity
import app.chirkut.call.CurrentCall
import app.chirkut.call.IncomingCallNotification
import app.chirkut.call.answersCall
import app.chirkut.call.showOverLockScreen
import app.chirkut.settings.SettingsRepository
import app.chirkut.ui.AutostartGuide
import app.chirkut.ui.ChirkutApp
import app.chirkut.ui.LockScreenCallGuide
import app.chirkut.ui.PendingOpen
import app.chirkut.ui.call.LocalCallCenter
import app.chirkut.ui.openTargetOf
import app.chirkut.ui.share.PendingShare
import app.chirkut.ui.share.sharedItemOf
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    companion object {
        // A deep link opens a second MainActivity, and the first one stops after the second
        // has started; the app is off screen only when the last one stops.
        private var startedCount = 0
    }

    private val app get() = application as ChirkutApplication
    private val callNotification by lazy { IncomingCallNotification(applicationContext) }

    // The authority of the app's own FileProvider (AndroidManifest.xml).
    private val ownFiles get() = "$packageName.files"

    override fun onStart() {
        super.onStart()
        startedCount += 1
        app.onScreen.value = !isInPictureInPictureMode
        app.updates.checkWhenDue()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        sharedItemOf(intent, ownFiles)?.let { PendingShare.item = it }
        openTargetOf(intent)?.let { PendingOpen.target.value = it }
        // When Android had closed the app, Answer arrives before the ringing screen is drawn. It
        // is kept as the activity's intent, where that screen looks for it.
        val ringing = app.callCenter.current.value as? CurrentCall.Ringing
        if (ringing != null && answersCall(intent, ringing.callId)) this.intent = intent
    }

    override fun onStop() {
        startedCount -= 1
        if (startedCount == 0) {
            app.onScreen.value = false
            // Who comes back later is not asked about a call that is long over.
            if (!isChangingConfigurations) app.callCenter.finished.value = null
            // Off screen, a call that is still ringing needs its notification to be seen.
            val ringing = app.callCenter.current.value as? CurrentCall.Ringing
            ringing?.let { callNotification.showIfWithdrawn(it) }
        }
        super.onStop()
    }

    // The app's own ringing screen replaces the call notification only once the person can see
    // it, which is when its window gets the focus. Not when the activity starts: a phone that
    // keeps the call screen behind its lock starts it and stops it again at once, and
    // withdrawing and posting the notification each time loops without anyone seeing the call.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) callNotification.cancel()
    }

    // The chats cannot be seen in the small window of a call, so messages notify as usual.
    // Closing that window stops the activity first, and it is then off screen too.
    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        val started = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        app.onScreen.value = started && !isInPictureInPictureMode
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        sharedItemOf(intent, ownFiles)?.let { PendingShare.item = it }
        // A screen that is made again, as after a rotation, still has the intent it started with.
        if (savedInstanceState == null) {
            openTargetOf(intent)?.let { PendingOpen.target.value = it }
        }
        lifecycleScope.launch { followCallOverLockScreen() }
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
                            LockScreenCallGuide(settings, repository)
                        }
                    }
                }
            }
        }
    }

    // Not in setContent: Compose stands still while the phone is locked, and a call that
    // arrives then would ring behind the lock screen.
    private suspend fun followCallOverLockScreen() {
        app.callCenter.current.collect { call -> showOverLockScreen(this, call != null) }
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
