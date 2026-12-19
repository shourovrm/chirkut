package app.chirkut.ui.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import app.chirkut.ChirkutApplication
import app.chirkut.storage.OwnProfile
import kotlinx.coroutines.launch

/** Loads the saved profile, shows EditProfileScreen and saves what the person changed. */
@Composable
fun EditProfileRoute(onDone: () -> Unit) {
    val application = LocalContext.current.applicationContext as ChirkutApplication
    val profiles = application.database.ownProfile()
    val scope = rememberCoroutineScope()
    // Reading the profile opens the database, so it runs off the main thread.
    val profile by produceState<OwnProfile?>(initialValue = null) {
        value = profiles.get() ?: OwnProfile(name = "", about = "")
    }
    val loaded = profile ?: return
    EditProfileScreen(
        profile = loaded,
        onBack = onDone,
        onSave = { changed ->
            scope.launch {
                profiles.save(changed)
                for (service in application.communities.all.value) service.profile.publishSoon()
                onDone()
            }
        }
    )
}
