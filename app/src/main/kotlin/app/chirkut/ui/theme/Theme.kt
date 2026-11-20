package app.chirkut.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

// Whether the app is drawn dark. It follows the phone unless the Theme setting says otherwise.
private val LocalDarkTheme = staticCompositionLocalOf { false }

@Composable
fun callColors(): CallColors = if (LocalDarkTheme.current) DarkCallColors else LightCallColors

@Composable
fun ChirkutTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = ChirkutTypography,
            shapes = ChirkutShapes,
            content = content
        )
    }
}
