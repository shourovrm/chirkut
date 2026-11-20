package app.chirkut

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import app.chirkut.appearance.AppliedSettings
import app.chirkut.appearance.LockGate
import app.chirkut.appearance.setScreenSecurity
import app.chirkut.settings.SettingsRepository
import app.chirkut.ui.ChirkutApp
import app.chirkut.ui.call.LocalCallCenter
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    // Without the permission messages arrive silently in the app; nothing else needs to change.
    private val askToNotify = registerForActivityResult(RequestPermission()) {}

    private val app get() = application as ChirkutApplication

    override fun onStart() {
        super.onStart()
        app.onScreen = true
    }

    override fun onStop() {
        app.onScreen = false
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (needsNotificationPermission()) {
            askToNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        lifecycleScope.launch {
            app.community.resume()
            // Messages are fetched for as long as the app is on screen.
            repeatOnLifecycle(Lifecycle.State.STARTED) { app.community.runWhileVisible() }
        }
        setContent {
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
                        }
                    }
                }
            }
        }
    }
}

private fun MainActivity.needsNotificationPermission() =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED
