package app.chirkut.ui.call

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import kotlinx.coroutines.delay

private const val HIDE_AFTER_MILLIS = 4_000L

/**
 * Tells [content] whether to show the name and the buttons of a video call. While [mayHide],
 * they go four seconds after the last touch, and a tap on the picture brings them back.
 */
@Composable
fun HidingControls(mayHide: Boolean, content: @Composable (shown: Boolean) -> Unit) {
    var shown by remember { mutableStateOf(true) }
    var touches by remember { mutableIntStateOf(0) }
    // Longer, or for ever, for a person who set that in the phone or uses a screen reader.
    val hideAfter = LocalAccessibilityManager.current?.calculateRecommendedTimeoutMillis(
        originalTimeoutMillis = HIDE_AFTER_MILLIS,
        containsControls = true
    ) ?: HIDE_AFTER_MILLIS
    LaunchedEffect(mayHide, shown, touches) {
        if (!mayHide) {
            shown = true
        } else if (shown) {
            delay(hideAfter)
            shown = false
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                // Seen before the buttons take it, so that pressing them counts as a touch.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    touches += 1
                }
            }
            .pointerInput(Unit) { detectTapGestures { shown = !shown } }
    ) {
        content(shown)
    }
    if (!shown) HiddenStatusBar()
}

@Composable
fun Fading(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) { content() }
}

@Composable
private fun HiddenStatusBar() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        bars.hide(WindowInsetsCompat.Type.statusBars())
        onDispose { bars.show(WindowInsetsCompat.Type.statusBars()) }
    }
}
