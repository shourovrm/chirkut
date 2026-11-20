package app.chirkut

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import app.chirkut.appearance.AppliedSettings
import app.chirkut.appearance.LockGate
import app.chirkut.appearance.setScreenSecurity
import app.chirkut.settings.SettingsRepository
import app.chirkut.ui.ChirkutApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val database = (application as ChirkutApplication).database
        setContent {
            val repository = remember { SettingsRepository(database.settings()) }
            // Nothing is drawn until the saved settings are known, so the app never
            // flashes the wrong theme or opens unlocked when App lock is on.
            val saved by repository.settings.collectAsState(initial = null)
            val settings = saved ?: return@setContent
            SideEffect { setScreenSecurity(this, settings.blockScreenshots) }
            AppliedSettings(settings) {
                LockGate(settings) {
                    Surface {
                        ChirkutApp()
                    }
                }
            }
        }
    }
}
