package app.chirkut.ui.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import app.chirkut.ChirkutApplication

/** The name in this person's own profile, empty while it is read. */
@Composable
fun rememberOwnName(): String {
    val profiles = (LocalContext.current.applicationContext as ChirkutApplication)
        .database.ownProfile()
    return produceState(initialValue = "") { value = profiles.get()?.name.orEmpty() }.value
}
