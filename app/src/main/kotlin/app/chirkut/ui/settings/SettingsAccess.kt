package app.chirkut.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import app.chirkut.ChirkutApplication
import app.chirkut.settings.AppSettings
import app.chirkut.settings.SettingsRepository
import kotlinx.coroutines.launch

/** The settings as they are now, and the way to change them. */
class SettingsAccess(
    val current: AppSettings,
    private val save: ((AppSettings) -> AppSettings) -> Unit
) {
    fun change(transform: (AppSettings) -> AppSettings) = save(transform)
}

/** Shows [content] once the saved settings have been read. */
@Composable
fun WithSettings(content: @Composable (SettingsAccess) -> Unit) {
    val context = LocalContext.current
    val repository = remember {
        SettingsRepository((context.applicationContext as ChirkutApplication).database.settings())
    }
    val scope = rememberCoroutineScope()
    val current by repository.settings.collectAsState(initial = null)
    val loaded = current ?: return
    content(SettingsAccess(loaded) { transform -> scope.launch { repository.update(transform) } })
}
