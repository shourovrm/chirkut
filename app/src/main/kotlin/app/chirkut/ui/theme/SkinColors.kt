package app.chirkut.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import app.chirkut.appearance.ChatSkin

// Values and their contrast are listed in docs/design-system.md, section Chat skins.

private const val RIVER_GROUND = 0xFFE8F1F4
private const val RIVER_PATTERN = 0xFFD6E6EC
private const val RIVER_OWN = 0xFFBFDDE8
private const val RIVER_ON_OWN = 0xFF0E2A36
private const val RIVER_OTHER = 0xFFF7FBFC
private const val RIVER_TEXT = 0xFF14262E
private const val RIVER_VARIANT = 0xFF41565F
private const val RIVER_ACCENT = 0xFF00677F
private const val RIVER_NIGHT_GROUND = 0xFF0E1C22
private const val RIVER_NIGHT_PATTERN = 0xFF16292F
private const val RIVER_NIGHT_OWN = 0xFF1D4553
private const val RIVER_NIGHT_ON_OWN = 0xFFE1F2F8
private const val RIVER_NIGHT_OTHER = 0xFF172B33
private const val RIVER_NIGHT_TEXT = 0xFFE3EEF2
private const val RIVER_NIGHT_VARIANT = 0xFF9DB6BF
private const val RIVER_NIGHT_ACCENT = 0xFF7FD0E6

private const val MUSTARD_GROUND = 0xFFFBF3D6
private const val MUSTARD_PATTERN = 0xFFF1E2A8
private const val MUSTARD_OWN = 0xFFF4DD7A
private const val MUSTARD_ON_OWN = 0xFF2E2500
private const val MUSTARD_OTHER = 0xFFFFFDF4
private const val MUSTARD_TEXT = 0xFF2A2410
private const val MUSTARD_VARIANT = 0xFF5E5224
private const val MUSTARD_ACCENT = 0xFF7A5C00
private const val MUSTARD_NIGHT_GROUND = 0xFF1C1A0D
private const val MUSTARD_NIGHT_PATTERN = 0xFF272410
private const val MUSTARD_NIGHT_OWN = 0xFF5A4A0E
private const val MUSTARD_NIGHT_ON_OWN = 0xFFFFF3C4
private const val MUSTARD_NIGHT_OTHER = 0xFF2A2713
private const val MUSTARD_NIGHT_TEXT = 0xFFF3EDD2
private const val MUSTARD_NIGHT_VARIANT = 0xFFD2C98F
private const val MUSTARD_NIGHT_ACCENT = 0xFFF2D14E

private const val FLAME_TREE_GROUND = 0xFFFBEDE6
private const val FLAME_TREE_PATTERN = 0xFFF4D8CC
private const val FLAME_TREE_OWN = 0xFFF6CDBD
private const val FLAME_TREE_ON_OWN = 0xFF3A1409
private const val FLAME_TREE_OTHER = 0xFFFFF9F6
private const val FLAME_TREE_TEXT = 0xFF2E1A14
private const val FLAME_TREE_VARIANT = 0xFF664538
private const val FLAME_TREE_ACCENT = 0xFFA82B14
private const val FLAME_TREE_NIGHT_GROUND = 0xFF1F1210
private const val FLAME_TREE_NIGHT_PATTERN = 0xFF2B1915
private const val FLAME_TREE_NIGHT_OWN = 0xFF6B2A1B
private const val FLAME_TREE_NIGHT_ON_OWN = 0xFFFFE6DD
private const val FLAME_TREE_NIGHT_OTHER = 0xFF301A15
private const val FLAME_TREE_NIGHT_TEXT = 0xFFF6E6E0
private const val FLAME_TREE_NIGHT_VARIANT = 0xFFC9A79D
private const val FLAME_TREE_NIGHT_ACCENT = 0xFFFF9E85

private const val TEA_GARDEN_GROUND = 0xFFEAF3E6
private const val TEA_GARDEN_PATTERN = 0xFFD8E8D2
private const val TEA_GARDEN_OWN = 0xFFC9E3C0
private const val TEA_GARDEN_ON_OWN = 0xFF11260F
private const val TEA_GARDEN_OTHER = 0xFFFAFDF8
private const val TEA_GARDEN_TEXT = 0xFF162615
private const val TEA_GARDEN_VARIANT = 0xFF415741
private const val TEA_GARDEN_ACCENT = 0xFF1F6B25
private const val TEA_GARDEN_NIGHT_GROUND = 0xFF101B10
private const val TEA_GARDEN_NIGHT_PATTERN = 0xFF182818
private const val TEA_GARDEN_NIGHT_OWN = 0xFF2B5A2C
private const val TEA_GARDEN_NIGHT_ON_OWN = 0xFFE6F6E0
private const val TEA_GARDEN_NIGHT_OTHER = 0xFF1B2C1B
private const val TEA_GARDEN_NIGHT_TEXT = 0xFFE4EFE1
private const val TEA_GARDEN_NIGHT_VARIANT = 0xFFB9D0B5
private const val TEA_GARDEN_NIGHT_ACCENT = 0xFF8BD48F

private const val DUSK_GROUND = 0xFFEEEAF6
private const val DUSK_PATTERN = 0xFFDDD6EC
private const val DUSK_OWN = 0xFFD9D0F0
private const val DUSK_ON_OWN = 0xFF1E1637
private const val DUSK_OTHER = 0xFFFBFAFE
private const val DUSK_TEXT = 0xFF1D1A2B
private const val DUSK_VARIANT = 0xFF504A68
private const val DUSK_ACCENT = 0xFF5033A0
private const val DUSK_NIGHT_GROUND = 0xFF15121F
private const val DUSK_NIGHT_PATTERN = 0xFF1E1A2C
private const val DUSK_NIGHT_OWN = 0xFF473A7A
private const val DUSK_NIGHT_ON_OWN = 0xFFEEE8FF
private const val DUSK_NIGHT_OTHER = 0xFF231E35
private const val DUSK_NIGHT_TEXT = 0xFFE9E5F5
private const val DUSK_NIGHT_VARIANT = 0xFFC4BCDD
private const val DUSK_NIGHT_ACCENT = 0xFFB7A1FF

/**
 * The colours a skin gives the messages of a chat: the ground and the motif drawn on it, the
 * own and the other bubbles with their text, the second line of text, and the accent that
 * draws the read ticks and links.
 */
data class SkinPalette(
    val ground: Color,
    val pattern: Color,
    val own: Color,
    val onOwn: Color,
    val other: Color,
    val text: Color,
    val textVariant: Color,
    val accent: Color
)

private class SkinLook(val day: SkinPalette, val night: SkinPalette)

// Chirkut is the look the app already has, taken from its own colours so it cannot differ.
private fun ColorScheme.skinPalette() = SkinPalette(
    ground = surface,
    pattern = surface,
    own = primaryContainer,
    onOwn = onPrimaryContainer,
    other = surfaceContainerLowest,
    text = onSurface,
    textVariant = onSurfaceVariant,
    accent = primary
)

private val ChirkutLook = SkinLook(LightColors.skinPalette(), DarkColors.skinPalette())

private val RiverLook = SkinLook(
    day = SkinPalette(
        ground = Color(RIVER_GROUND),
        pattern = Color(RIVER_PATTERN),
        own = Color(RIVER_OWN),
        onOwn = Color(RIVER_ON_OWN),
        other = Color(RIVER_OTHER),
        text = Color(RIVER_TEXT),
        textVariant = Color(RIVER_VARIANT),
        accent = Color(RIVER_ACCENT)
    ),
    night = SkinPalette(
        ground = Color(RIVER_NIGHT_GROUND),
        pattern = Color(RIVER_NIGHT_PATTERN),
        own = Color(RIVER_NIGHT_OWN),
        onOwn = Color(RIVER_NIGHT_ON_OWN),
        other = Color(RIVER_NIGHT_OTHER),
        text = Color(RIVER_NIGHT_TEXT),
        textVariant = Color(RIVER_NIGHT_VARIANT),
        accent = Color(RIVER_NIGHT_ACCENT)
    )
)

private val MustardLook = SkinLook(
    day = SkinPalette(
        ground = Color(MUSTARD_GROUND),
        pattern = Color(MUSTARD_PATTERN),
        own = Color(MUSTARD_OWN),
        onOwn = Color(MUSTARD_ON_OWN),
        other = Color(MUSTARD_OTHER),
        text = Color(MUSTARD_TEXT),
        textVariant = Color(MUSTARD_VARIANT),
        accent = Color(MUSTARD_ACCENT)
    ),
    night = SkinPalette(
        ground = Color(MUSTARD_NIGHT_GROUND),
        pattern = Color(MUSTARD_NIGHT_PATTERN),
        own = Color(MUSTARD_NIGHT_OWN),
        onOwn = Color(MUSTARD_NIGHT_ON_OWN),
        other = Color(MUSTARD_NIGHT_OTHER),
        text = Color(MUSTARD_NIGHT_TEXT),
        textVariant = Color(MUSTARD_NIGHT_VARIANT),
        accent = Color(MUSTARD_NIGHT_ACCENT)
    )
)

private val FlameTreeLook = SkinLook(
    day = SkinPalette(
        ground = Color(FLAME_TREE_GROUND),
        pattern = Color(FLAME_TREE_PATTERN),
        own = Color(FLAME_TREE_OWN),
        onOwn = Color(FLAME_TREE_ON_OWN),
        other = Color(FLAME_TREE_OTHER),
        text = Color(FLAME_TREE_TEXT),
        textVariant = Color(FLAME_TREE_VARIANT),
        accent = Color(FLAME_TREE_ACCENT)
    ),
    night = SkinPalette(
        ground = Color(FLAME_TREE_NIGHT_GROUND),
        pattern = Color(FLAME_TREE_NIGHT_PATTERN),
        own = Color(FLAME_TREE_NIGHT_OWN),
        onOwn = Color(FLAME_TREE_NIGHT_ON_OWN),
        other = Color(FLAME_TREE_NIGHT_OTHER),
        text = Color(FLAME_TREE_NIGHT_TEXT),
        textVariant = Color(FLAME_TREE_NIGHT_VARIANT),
        accent = Color(FLAME_TREE_NIGHT_ACCENT)
    )
)

private val TeaGardenLook = SkinLook(
    day = SkinPalette(
        ground = Color(TEA_GARDEN_GROUND),
        pattern = Color(TEA_GARDEN_PATTERN),
        own = Color(TEA_GARDEN_OWN),
        onOwn = Color(TEA_GARDEN_ON_OWN),
        other = Color(TEA_GARDEN_OTHER),
        text = Color(TEA_GARDEN_TEXT),
        textVariant = Color(TEA_GARDEN_VARIANT),
        accent = Color(TEA_GARDEN_ACCENT)
    ),
    night = SkinPalette(
        ground = Color(TEA_GARDEN_NIGHT_GROUND),
        pattern = Color(TEA_GARDEN_NIGHT_PATTERN),
        own = Color(TEA_GARDEN_NIGHT_OWN),
        onOwn = Color(TEA_GARDEN_NIGHT_ON_OWN),
        other = Color(TEA_GARDEN_NIGHT_OTHER),
        text = Color(TEA_GARDEN_NIGHT_TEXT),
        textVariant = Color(TEA_GARDEN_NIGHT_VARIANT),
        accent = Color(TEA_GARDEN_NIGHT_ACCENT)
    )
)

private val DuskLook = SkinLook(
    day = SkinPalette(
        ground = Color(DUSK_GROUND),
        pattern = Color(DUSK_PATTERN),
        own = Color(DUSK_OWN),
        onOwn = Color(DUSK_ON_OWN),
        other = Color(DUSK_OTHER),
        text = Color(DUSK_TEXT),
        textVariant = Color(DUSK_VARIANT),
        accent = Color(DUSK_ACCENT)
    ),
    night = SkinPalette(
        ground = Color(DUSK_NIGHT_GROUND),
        pattern = Color(DUSK_NIGHT_PATTERN),
        own = Color(DUSK_NIGHT_OWN),
        onOwn = Color(DUSK_NIGHT_ON_OWN),
        other = Color(DUSK_NIGHT_OTHER),
        text = Color(DUSK_NIGHT_TEXT),
        textVariant = Color(DUSK_NIGHT_VARIANT),
        accent = Color(DUSK_NIGHT_ACCENT)
    )
)

private fun ChatSkin.look(): SkinLook = when (this) {
    ChatSkin.Chirkut -> ChirkutLook
    ChatSkin.River -> RiverLook
    ChatSkin.Mustard -> MustardLook
    ChatSkin.FlameTree -> FlameTreeLook
    ChatSkin.TeaGarden -> TeaGardenLook
    ChatSkin.Dusk -> DuskLook
}

internal fun ChatSkin.palette(dark: Boolean): SkinPalette {
    val look = look()
    return if (dark) look.night else look.day
}

/** The scheme with the skin's colours in the roles the ground and the messages draw with. */
internal fun ColorScheme.withSkin(palette: SkinPalette): ColorScheme = copy(
    primary = palette.accent,
    primaryContainer = palette.own,
    onPrimaryContainer = palette.onOwn,
    background = palette.ground,
    onBackground = palette.text,
    surface = palette.ground,
    onSurface = palette.text,
    onSurfaceVariant = palette.textVariant,
    surfaceContainerLowest = palette.other
)

/**
 * The scheme for the bars around the messages: the skin's deeper tone, the accent on the
 * button, the own bubble's colour on the field's border and the recording card's quiet
 * button, and the other bubble's colour on the menu.
 */
internal fun ColorScheme.withSkinFrame(palette: SkinPalette): ColorScheme = withSkin(palette).copy(
    onPrimary = palette.ground,
    secondaryContainer = palette.own,
    onSecondaryContainer = palette.onOwn,
    background = palette.pattern,
    surface = palette.pattern,
    surfaceContainer = palette.other,
    outlineVariant = palette.own
)
