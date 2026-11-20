package app.chirkut.ui.conversation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import app.chirkut.R
import kotlinx.coroutines.delay

private const val PROGRESS_INTERVAL_MS = 100L

/** Shows notices in the snackbar, moves a playing voice note's progress and cleans up. */
@Composable
fun MediaEffects(state: ConversationState, snackbar: SnackbarHostState) {
    val context = LocalContext.current
    LaunchedEffect(state.notice) {
        val notice = state.notice ?: return@LaunchedEffect
        state.notice = null
        snackbar.showSnackbar(context.getString(notice))
    }
    LaunchedEffect(state.keptMinutes) {
        val minutes = state.keptMinutes ?: return@LaunchedEffect
        state.keptMinutes = null
        snackbar.showSnackbar(context.getString(R.string.media_video_cut, minutes))
    }
    LaunchedEffect(state.player.playing) {
        while (state.player.playing) {
            state.player.refresh()
            delay(PROGRESS_INTERVAL_MS)
        }
    }
    DisposableEffect(state) { onDispose(state::release) }
}
