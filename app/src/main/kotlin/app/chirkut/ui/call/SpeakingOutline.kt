package app.chirkut.ui.call

import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** Marks the person who speaks with an outline in the main colour. */
@Composable
fun Modifier.speakingOutline(speaking: Boolean, shape: Shape): Modifier {
    if (!speaking) return this
    return border(4.dp, MaterialTheme.colorScheme.primary, shape)
}
