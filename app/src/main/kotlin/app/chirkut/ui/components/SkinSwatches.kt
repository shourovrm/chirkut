package app.chirkut.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.chirkut.R
import app.chirkut.appearance.ChatSkin
import app.chirkut.ui.theme.Spacing
import app.chirkut.ui.theme.skinPalette

/** The skins as round swatches in one row. The first one, null, follows each chat. */
@Composable
fun SkinSwatches(selected: ChatSkin?, onSelect: (ChatSkin?) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Swatch(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.choice(selected == null) { onSelect(null) }
        ) {
            Text(
                text = stringResource(R.string.settings_choice_auto),
                style = MaterialTheme.typography.labelSmall
            )
        }
        for (skin in ChatSkin.entries) {
            val name = skin.label()
            Swatch(
                color = skinPalette(skin).own,
                modifier = Modifier
                    .choice(skin == selected) { onSelect(skin) }
                    .semantics { contentDescription = name }
            )
        }
    }
}

@Composable
private fun Swatch(color: Color, modifier: Modifier, content: @Composable () -> Unit = {}) {
    Box(
        modifier = modifier.background(color, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

// The ring of the chosen swatch stands a little away from its colour.
@Composable
private fun Modifier.choice(selected: Boolean, onClick: () -> Unit): Modifier {
    val ring = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    return size(Spacing.dp40)
        .clip(CircleShape)
        .selectable(selected, role = Role.RadioButton, onClick = onClick)
        .border(2.dp, ring, CircleShape)
        .padding(4.dp)
}
