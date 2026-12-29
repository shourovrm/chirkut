package app.chirkut.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import app.chirkut.R
import app.chirkut.appearance.ChatSkin
import app.chirkut.settings.AppLanguage
import app.chirkut.settings.TextSize
import app.chirkut.settings.ThemeChoice
import app.chirkut.ui.components.SectionHeader
import app.chirkut.ui.components.Segments
import app.chirkut.ui.components.SkinSwatches
import app.chirkut.ui.theme.Spacing

/** The language, the theme, the size of texts and the chat skin. A change shows at once. */
@Composable
fun AppearanceScreen(access: SettingsAccess, nav: SettingsNav) {
    val settings = access.current
    SettingsPage(R.string.settings_appearance, nav.back) {
        Part(R.string.settings_language) {
            val choice = Choice(AppLanguage.entries, settings.language) { picked ->
                access.change { it.copy(language = picked) }
            }
            Segments(choice) { Text(labelOf(it)) }
        }
        Part(R.string.settings_theme) {
            val choice = Choice(ThemeChoice.entries, settings.theme) { picked ->
                access.change { it.copy(theme = picked) }
            }
            Segments(choice) { Text(labelOf(it)) }
        }
        Part(R.string.settings_text_size) {
            val choice = Choice(TextSize.entries, settings.textSize) { picked ->
                access.change { it.copy(textSize = picked) }
            }
            Segments(choice) { SizeLetter(it) }
            TextSample()
        }
        Part(R.string.skin_chat_title) {
            SkinSwatches(ChatSkin.fromId(settings.ownSkin)) { picked ->
                access.change { it.copy(ownSkin = picked?.id.orEmpty()) }
            }
        }
    }
}

@Composable
private fun Part(@StringRes title: Int, content: @Composable () -> Unit) {
    SectionHeader(stringResource(title))
    Column(
        modifier = Modifier.padding(horizontal = Spacing.dp16, vertical = Spacing.dp8),
        verticalArrangement = Arrangement.spacedBy(Spacing.dp16)
    ) {
        content()
    }
}

/** The letter A as large as texts are with [size]. */
@Composable
private fun SizeLetter(size: TextSize) {
    val name = labelOf(size)
    Text(
        text = stringResource(R.string.settings_text_size_letter),
        modifier = Modifier.clearAndSetSemantics { contentDescription = name },
        fontSize = MaterialTheme.typography.bodyLarge.fontSize * size.scale
    )
}

/** A message at the chosen size, so the choice can be judged here. */
@Composable
private fun TextSample() {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.medium
    ) {
        Text(
            text = stringResource(R.string.settings_text_sample),
            modifier = Modifier.padding(horizontal = Spacing.dp16, vertical = Spacing.dp8),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}
