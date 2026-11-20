package app.chirkut.ui.theme

import androidx.compose.ui.unit.dp

// Screens take every distance from here. The allowed steps are the multiples of 8dp
// listed in docs/design-system.md, section Space; a step is added when a screen needs it.
object Spacing {
    val dp4 = 4.dp
    val dp8 = 8.dp
    val dp16 = 16.dp
    val dp24 = 24.dp
}

object Sizes {
    val avatar = 40.dp
    val communityAvatar = 32.dp
    val inlineIcon = 16.dp
}

// The logo drawable keeps a margin for the launcher mask, so the medallion fills
// about 60 percent of this size.
val WelcomeLogoSize = 216.dp
