package app.chirkut.ui.theme

import androidx.compose.ui.unit.dp

// Screens take every distance from here: 4dp and the multiples of 8dp that
// docs/design-system.md allows.
object Spacing {
    val dp4 = 4.dp
    val dp8 = 8.dp
    val dp16 = 16.dp
    val dp24 = 24.dp
    val dp32 = 32.dp
    val dp40 = 40.dp
    val dp48 = 48.dp
    val dp56 = 56.dp
    val dp64 = 64.dp
}

// Sizes shared by more than one screen. A size only one area needs lives in that
// area's own file in this package.
object Sizes {
    val inlineIcon = 16.dp
    val smallAvatar = 24.dp
    val communityAvatar = 32.dp
    val avatar = 40.dp
    val profileRowAvatar = 56.dp
    val largeAvatar = 96.dp

    // Keeps a long value from pushing the label of its row aside.
    val rowValueMaxWidth = 160.dp
}

// The logo drawable keeps a margin for the launcher mask, so the medallion fills
// about 60 percent of this size.
val WelcomeLogoSize = 216.dp
