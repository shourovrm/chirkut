package app.chirkut.appearance

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.Density
import app.chirkut.settings.AppLanguage
import app.chirkut.settings.AppSettings
import app.chirkut.ui.theme.ChirkutTheme
import java.util.Locale

/**
 * Puts the Theme, Text size and Language settings into effect for everything inside it.
 * Place it once, at the root of the app.
 */
@Composable
fun AppliedSettings(settings: AppSettings, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val localized = remember(context, settings.language) {
        LocalizedContext(context, settings.language.locale())
    }
    val density = LocalDensity.current
    val scaled = Density(density.density, density.fontScale * settings.textSize.scale)
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalConfiguration provides localized.resources.configuration,
        LocalResources provides localized.resources,
        LocalDensity provides scaled
    ) {
        ChirkutTheme(darkTheme = isDark(settings.theme, isSystemInDarkTheme()), content = content)
    }
}

private fun AppLanguage.locale(): Locale = when (this) {
    AppLanguage.English -> Locale.forLanguageTag("en")
    AppLanguage.Bangla -> Locale.forLanguageTag("bn")
}

// Only the resources change. Everything else still reaches the Activity underneath.
private class LocalizedContext(base: Context, locale: Locale) : ContextWrapper(base) {
    private val localizedResources: Resources = run {
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(locale)
        base.createConfigurationContext(configuration).resources
    }

    override fun getResources(): Resources = localizedResources
}
