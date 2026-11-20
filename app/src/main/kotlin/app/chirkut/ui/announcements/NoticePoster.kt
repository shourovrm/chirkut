package app.chirkut.ui.announcements

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import app.chirkut.ChirkutApplication

/** The person using this phone as a notice's author, or null until their profile is read. */
@Composable
fun rememberPoster(): State<NoticeAuthor?> {
    val profiles = (LocalContext.current.applicationContext as ChirkutApplication)
        .database.ownProfile()
    return produceState<NoticeAuthor?>(initialValue = null) {
        value = profiles.get()?.let { NoticeAuthor(it.name, it.name.take(1).uppercase(), 0) }
    }
}
