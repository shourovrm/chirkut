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
import app.chirkut.storage.OwnProfile
import app.chirkut.ui.profile.EditProfileScreen
import kotlinx.coroutines.launch

/**
 * Shows [content] once this person has a name. A person who opened a setup or invite link
 * on a fresh install is first asked for their name and optional photo, then setup goes on.
 */
@Composable
fun ProfileFirst(onBack: () -> Unit, content: @Composable () -> Unit) {
    val profiles = (LocalContext.current.applicationContext as ChirkutApplication)
        .database.ownProfile()
    val scope = rememberCoroutineScope()
    // Reading the profile opens the database, so it runs off the main thread.
    var named by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) { named = profiles.get()?.name?.isNotBlank() == true }
    when (named) {
        null -> Unit
        true -> content()
        false -> EditProfileScreen(
            profile = OwnProfile(name = "", about = ""),
            onBack = onBack,
            onSave = { chosen ->
                scope.launch {
                    profiles.save(chosen)
                    named = true
                }
            }
        )
    }
}
