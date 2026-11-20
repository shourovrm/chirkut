package app.chirkut.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import app.chirkut.R

// Inter has no Bangla letters, so Bangla text falls back to the phone's own Bangla
// font, which is Noto Sans Bengali on stock Android.
private val Inter = FontFamily(
    interAt(FontWeight.Normal),
    interAt(FontWeight.Medium),
    interAt(FontWeight.SemiBold)
)

// inter.ttf is one variable font file; each weight is a setting of its weight axis.
private fun interAt(weight: FontWeight) = Font(
    resId = R.font.inter,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
)

private val Material = Typography()

private fun TextStyle.asText() = copy(fontFamily = Inter)

private fun TextStyle.asTitle() = copy(fontFamily = Inter, fontWeight = FontWeight.SemiBold)

// Sizes and line heights stay Material 3. Only the face and the title weight change.
internal val ChirkutTypography = Typography(
    displayLarge = Material.displayLarge.asText(),
    displayMedium = Material.displayMedium.asText(),
    displaySmall = Material.displaySmall.asText(),
    headlineLarge = Material.headlineLarge.asTitle(),
    headlineMedium = Material.headlineMedium.asTitle(),
    headlineSmall = Material.headlineSmall.asTitle(),
    titleLarge = Material.titleLarge.asTitle(),
    titleMedium = Material.titleMedium.asText(),
    titleSmall = Material.titleSmall.asText(),
    bodyLarge = Material.bodyLarge.asText(),
    bodyMedium = Material.bodyMedium.asText(),
    bodySmall = Material.bodySmall.asText(),
    labelLarge = Material.labelLarge.asText(),
    labelMedium = Material.labelMedium.asText(),
    labelSmall = Material.labelSmall.asText()
)
