package app.chirkut.ui.call

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

/** Takes the phone's status bar away for as long as this is on screen. */
@Composable
fun HiddenStatusBar() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        bars.hide(WindowInsetsCompat.Type.statusBars())
        onDispose { bars.show(WindowInsetsCompat.Type.statusBars()) }
    }
}

/** Draws the clock and the signs of the status bar light, for a ground that is always dark. */
@Composable
fun LightStatusIcons() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        val before = bars.isAppearanceLightStatusBars
        bars.isAppearanceLightStatusBars = false
        onDispose { bars.isAppearanceLightStatusBars = before }
    }
}
