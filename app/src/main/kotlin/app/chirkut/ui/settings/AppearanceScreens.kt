package app.chirkut.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import app.chirkut.R
import app.chirkut.appearance.ChatSkin
import app.chirkut.settings.AppLanguage
import app.chirkut.settings.TextSize
import app.chirkut.settings.ThemeChoice
import app.chirkut.ui.components.NoSkinRow
import app.chirkut.ui.components.SkinPicker
import app.chirkut.ui.theme.Spacing

@Composable
fun AppearanceScreen(access: SettingsAccess, nav: SettingsNav) {
    val settings = access.current
    SettingsPage(R.string.settings_appearance, nav.back) {
        ValueRow(
            R.string.settings_language,
            labelOf(settings.language),
            onClick = { nav.open(LANGUAGE_ROUTE) }
        )
        ValueRow(
            R.string.settings_theme,
            labelOf(settings.theme),
            onClick = { nav.open(THEME_ROUTE) }
        )
        ValueRow(
            R.string.settings_text_size,
            labelOf(settings.textSize),
            onClick = { nav.open(TEXT_SIZE_ROUTE) }
        )
        ValueRow(
            R.string.skin_chat_title,
            ownSkinLabel(settings.ownSkin),
            onClick = { nav.open(SKIN_ROUTE) }
        )
    }
}

@Composable
fun LanguageScreen(access: SettingsAccess, nav: SettingsNav) {
    val choice = Choice(AppLanguage.entries, access.current.language) { picked ->
        access.change { it.copy(language = picked) }
    }
    ChoiceScreen(R.string.settings_language, choice, nav.back)
}

@Composable
fun ThemeScreen(access: SettingsAccess, nav: SettingsNav) {
    val choice = Choice(ThemeChoice.entries, access.current.theme) { picked ->
        access.change { it.copy(theme = picked) }
    }
    ChoiceScreen(R.string.settings_theme, choice, nav.back)
}

/** The skin for all chats on this phone. The skin chosen for one chat on this phone is first. */
@Composable
fun ChatSkinSettingsScreen(access: SettingsAccess, nav: SettingsNav) {
    val selected = ChatSkin.fromId(access.current.ownSkin)
    SettingsPage(R.string.skin_chat_title, nav.back) {
        SkinPicker(
            selected,
            onSelect = { picked -> access.change { it.copy(ownSkin = picked.id) } }
        ) {
            NoSkinRow(R.string.skin_same_as_each_chat, selected == null) {
                access.change { it.copy(ownSkin = "") }
            }
        }
    }
}

@Composable
fun TextSizeScreen(access: SettingsAccess, nav: SettingsNav) {
    val settings = access.current
    SettingsPage(R.string.settings_text_size, nav.back) {
        TextSizeSample(settings.textSize)
        ChoiceList(
            Choice(TextSize.entries, settings.textSize) { picked ->
                access.change { it.copy(textSize = picked) }
            }
        )
    }
}

/** A message drawn at the chosen size, so the choice can be judged before leaving. */
@Composable
private fun TextSizeSample(size: TextSize) {
    val density = LocalDensity.current
    val scaled = Density(density.density, density.fontScale * size.scale)
    CompositionLocalProvider(LocalDensity provides scaled) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.dp16)
        ) {
            Column(Modifier.padding(Spacing.dp16)) {
                Text(SettingsSample.TEXT_SIZE_BANGLA, style = MaterialTheme.typography.bodyLarge)
                Text(SettingsSample.TEXT_SIZE_ENGLISH, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
