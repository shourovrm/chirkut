package app.chirkut.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Values and their uses are listed in docs/design-system.md, section Colour.

private const val WHITE = 0xFFFFFFFF
private const val TEAL = 0xFF007F7B
private const val TEAL_PALE = 0xFFD3ECEA
private const val TEAL_INK = 0xFF0B2A29
private const val PINK = 0xFFD4045C
private const val RED = 0xFFB3261E
private const val CREAM = 0xFFFAF8F3
private const val CREAM_NAV = 0xFFF2EEE5
private const val CREAM_HIGH = 0xFFEEEAE0
private const val CREAM_LINE = 0xFFDDD8CC
private const val INK = 0xFF162524
private const val INK_SOFT = 0xFF536563
private const val TEAL_BRIGHT = 0xFF5CCFC8
private const val TEAL_NIGHT_INK = 0xFF00302E
private const val TEAL_DEEP = 0xFF0E4B48
private const val TEAL_MIST = 0xFFE3F5F3
private const val PINK_BRIGHT = 0xFFFF7FB0
private const val PINK_INK = 0xFF4A0020
private const val RED_SOFT = 0xFFFFB4AB
private const val NIGHT = 0xFF0F1A1A
private const val NIGHT_LOW = 0xFF182626
private const val NIGHT_NAV = 0xFF152222
private const val NIGHT_HIGH = 0xFF223333
private const val NIGHT_LINE = 0xFF2C403F
private const val MIST = 0xFFE3EEEC
private const val MIST_SOFT = 0xFF9DB3B0

private const val AVATAR_PINK = 0xFFC2306C
private const val AVATAR_GOLD = 0xFF8A6800
private const val AVATAR_BLUE = 0xFF5868B8
private const val AVATAR_PURPLE = 0xFF8756A6

// A person or group without a photo gets one of these, with white initials.
internal val AvatarColors = listOf(
    Color(TEAL),
    Color(AVATAR_PINK),
    Color(AVATAR_GOLD),
    Color(AVATAR_BLUE),
    Color(AVATAR_PURPLE)
)

private const val CALL_WATERMARK_LIGHT = 0xFFEFE9DC
private const val CALL_GROUND_DARK = 0xFF0B4F4C
private const val CALL_WATERMARK_DARK = 0xFF12615D
private const val CALL_SOFT_DARK = 0xFFBFE0DD
private const val END_CALL_RED = 0xFFC62828
private const val CALL_NOTICE = 0xFFFFF3C4
private const val CALL_NOTICE_INK = 0xFF2E2500

/** The call screens have their own ground, with the logo's petals as a watermark. */
data class CallColors(
    val ground: Color,
    val watermark: Color,
    val content: Color,
    val contentVariant: Color
)

internal val LightCallColors = CallColors(
    ground = Color(CREAM),
    watermark = Color(CALL_WATERMARK_LIGHT),
    content = Color(INK),
    contentVariant = Color(INK_SOFT)
)

internal val DarkCallColors = CallColors(
    ground = Color(CALL_GROUND_DARK),
    watermark = Color(CALL_WATERMARK_DARK),
    content = Color(WHITE),
    contentVariant = Color(CALL_SOFT_DARK)
)

/** End and Decline, in both themes, with a white icon. */
val EndCallColor = Color(END_CALL_RED)

/** The strip that says the connection is weak, over the picture of a video call. */
val CallNoticeColor = Color(CALL_NOTICE)
val OnCallNoticeColor = Color(CALL_NOTICE_INK)

// The secondary roles repeat the primary ones so that no Material default colour shows.

internal val LightColors = lightColorScheme(
    primary = Color(TEAL),
    onPrimary = Color(WHITE),
    primaryContainer = Color(TEAL_PALE),
    onPrimaryContainer = Color(TEAL_INK),
    secondary = Color(TEAL),
    onSecondary = Color(WHITE),
    secondaryContainer = Color(TEAL_PALE),
    onSecondaryContainer = Color(TEAL_INK),
    tertiary = Color(PINK),
    onTertiary = Color(WHITE),
    error = Color(RED),
    background = Color(CREAM),
    onBackground = Color(INK),
    surface = Color(CREAM),
    onSurface = Color(INK),
    onSurfaceVariant = Color(INK_SOFT),
    surfaceContainerLowest = Color(WHITE),
    surfaceContainerLow = Color(CREAM),
    surfaceContainer = Color(CREAM_NAV),
    surfaceContainerHigh = Color(CREAM_HIGH),
    surfaceContainerHighest = Color(CREAM_HIGH),
    outline = Color(INK_SOFT),
    outlineVariant = Color(CREAM_LINE)
)

internal val DarkColors = darkColorScheme(
    primary = Color(TEAL_BRIGHT),
    onPrimary = Color(TEAL_NIGHT_INK),
    primaryContainer = Color(TEAL_DEEP),
    onPrimaryContainer = Color(TEAL_MIST),
    secondary = Color(TEAL_BRIGHT),
    onSecondary = Color(TEAL_NIGHT_INK),
    secondaryContainer = Color(TEAL_DEEP),
    onSecondaryContainer = Color(TEAL_MIST),
    tertiary = Color(PINK_BRIGHT),
    onTertiary = Color(PINK_INK),
    error = Color(RED_SOFT),
    background = Color(NIGHT),
    onBackground = Color(MIST),
    surface = Color(NIGHT),
    onSurface = Color(MIST),
    onSurfaceVariant = Color(MIST_SOFT),
    surfaceContainerLowest = Color(NIGHT_LOW),
    surfaceContainerLow = Color(NIGHT_NAV),
    surfaceContainer = Color(NIGHT_NAV),
    surfaceContainerHigh = Color(NIGHT_HIGH),
    surfaceContainerHighest = Color(NIGHT_HIGH),
    outline = Color(MIST_SOFT),
    outlineVariant = Color(NIGHT_LINE)
)
