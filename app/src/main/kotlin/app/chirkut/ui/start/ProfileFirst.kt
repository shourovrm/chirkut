package app.chirkut.ui.start

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.chirkut.ChirkutApplication
import app.chirkut.settings.AppLanguage
import app.chirkut.ui.profile.FirstProfileScreen
import app.chirkut.ui.settings.WithSettings
import kotlinx.coroutines.launch

/**
 * Shows [content] once this person has a name. On a fresh install, also when a setup or invite
 * link opened the app, they are first asked for their name and optional photo.
 */
@Composable
fun ProfileFirst(content: @Composable () -> Unit) {
    val profiles = (LocalContext.current.applicationContext as ChirkutApplication)
        .database.ownProfile()
    val scope = rememberCoroutineScope()
    // Reading the profile opens the database, so it runs off the main thread.
    var named by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) { named = profiles.get()?.name?.isNotBlank() == true }
    when (named) {
        null -> Unit
        true -> content()
        false -> WithSettings { settings ->
            FirstProfileScreen(
                onChangeLanguage = {
                    settings.change { it.copy(language = otherLanguage(it.language)) }
                },
                onContinue = { chosen ->
                    scope.launch {
                        profiles.save(chosen)
                        named = true
                    }
                }
            )
        }
    }
}

private fun otherLanguage(language: AppLanguage): AppLanguage = when (language) {
    AppLanguage.English -> AppLanguage.Bangla
    AppLanguage.Bangla -> AppLanguage.English
}
