package app.chirkut

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as ChirkutApplication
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

    // A setup link opened while the app is running: start again so navigation reads it.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.data != null) recreate()
    }
}
