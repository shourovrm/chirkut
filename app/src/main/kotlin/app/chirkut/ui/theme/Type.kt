package app.chirkut.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import app.chirkut.R

// Hind Siliguri is drawn for Bangla and Latin together, so both scripts share one face.
private val HindSiliguri = FontFamily(
    Font(R.font.hind_siliguri_regular, FontWeight.Normal),
    Font(R.font.hind_siliguri_medium, FontWeight.Medium),
    Font(R.font.hind_siliguri_semibold, FontWeight.SemiBold)
)

private val Material = Typography()

private fun TextStyle.asText() = copy(fontFamily = HindSiliguri)

private fun TextStyle.asTitle() = copy(fontFamily = HindSiliguri, fontWeight = FontWeight.SemiBold)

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
