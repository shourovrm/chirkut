package app.chirkut.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Text fields take extraSmall, chips and messages small, cards and buttons medium,
// the floating button large. See docs/design-system.md, section Direction.
internal val ChirkutShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

/** The panel that holds the messages of a chat between its two bars. */
internal val SkinPanelShape = RoundedCornerShape(24.dp)
