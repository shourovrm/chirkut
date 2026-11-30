package app.chirkut.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.chirkut.appearance.ChatSkin
import app.chirkut.ui.theme.Spacing
import app.chirkut.ui.theme.skinPalette

/**
 * The skins as radio buttons, each with a small preview. [leading] is a row before them for a
 * choice that picks no skin of its own, such as [NoSkinRow]; it is part of the same group.
 */
@Composable
fun SkinPicker(
    selected: ChatSkin?,
    onSelect: (ChatSkin) -> Unit,
    leading: @Composable () -> Unit = {}
) {
    Column(Modifier.selectableGroup()) {
        leading()
        for (skin in ChatSkin.entries) {
            SkinRow(skin, skin == selected, onClick = { onSelect(skin) })
        }
    }
}

/** A row of a [SkinPicker] that picks no skin, such as Same as the chat. */
@Composable
fun NoSkinRow(@StringRes label: Int, selected: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(label)) },
        leadingContent = { RadioButton(selected = selected, onClick = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.selectable(
            selected = selected,
            role = Role.RadioButton,
            onClick = onClick
        )
    )
}

@Composable
private fun SkinRow(skin: ChatSkin, selected: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(skin.label()) },
        leadingContent = { RadioButton(selected = selected, onClick = null) },
        trailingContent = { SkinPreview(skin) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.selectable(
            selected = selected,
            role = Role.RadioButton,
            onClick = onClick
        )
    )
}

// The ground with one bubble from others and one of the reader's own. The line keeps a ground
// that is close to the screen's own visible.
@Composable
private fun SkinPreview(skin: ChatSkin) {
    val palette = skinPalette(skin)
    val shape = MaterialTheme.shapes.small
    Column(
        modifier = Modifier
            .size(width = Spacing.dp56, height = Spacing.dp40)
            .background(palette.ground, shape)
            .border(2.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(Spacing.dp8),
        verticalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        PreviewBubble(palette.other, Modifier)
        PreviewBubble(palette.own, Modifier.align(Alignment.End))
    }
}

@Composable
private fun PreviewBubble(color: Color, modifier: Modifier) {
    Box(
        modifier = modifier
            .size(width = Spacing.dp24, height = Spacing.dp8)
            .background(color, MaterialTheme.shapes.small)
    )
}
