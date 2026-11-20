package app.chirkut.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun callColors(): CallColors = if (isSystemInDarkTheme()) DarkCallColors else LightCallColors

@Composable
fun ChirkutTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography = ChirkutTypography,
        shapes = ChirkutShapes,
        content = content
    )
}
