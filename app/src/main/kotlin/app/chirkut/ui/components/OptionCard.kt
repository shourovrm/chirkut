package app.chirkut.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.chirkut.ui.theme.Spacing

/** One of a few choices, on a card with a radio button. */
@Composable
fun OptionCard(selected: Boolean, onSelect: () -> Unit, text: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val outline = if (selected) colors.primary else colors.outlineVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(colors.surfaceContainerLowest)
            .border(2.dp, outline, MaterialTheme.shapes.medium)
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
            .padding(Spacing.dp16),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        text()
    }
}

/** What an [OptionCard] says: its title and the lines below it. */
@Composable
fun OptionText(@StringRes title: Int, lines: List<String>) {
    Column(Modifier.padding(start = Spacing.dp16)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
        for (line in lines) {
            Text(
                text = line,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
