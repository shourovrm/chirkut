package app.chirkut.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import app.chirkut.appearance.ChatSkin

// Whether the app is drawn dark. It follows the phone unless the Theme setting says otherwise.
private val LocalDarkTheme = staticCompositionLocalOf { false }

@Composable
fun callColors(): CallColors = if (LocalDarkTheme.current) DarkCallColors else LightCallColors

/** The colours of [skin] in the theme the app is drawn in. */
@Composable
fun skinPalette(skin: ChatSkin): SkinPalette = skin.palette(LocalDarkTheme.current)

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

/**
 * Draws [content] on the ground of [skin], with the motif behind it and the skin's colours for
 * the messages. Null while the skin is not known: the app's own colours, so that a chat does
 * not flash another skin.
 */
@Composable
fun ChatSkinGround(skin: ChatSkin?, modifier: Modifier, content: @Composable () -> Unit) {
    if (skin == null) {
        Box(modifier) { content() }
        return
    }
    val palette = skinPalette(skin)
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.withSkin(palette),
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes
    ) {
        Box(modifier.background(palette.ground).skinPattern(skin, palette.pattern)) { content() }
    }
}
