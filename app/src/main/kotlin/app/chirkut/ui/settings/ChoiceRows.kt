package app.chirkut.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import app.chirkut.R

/** The options of one setting, the chosen one, and what to do when another is picked. */
data class Choice<T : Enum<T>>(
    val options: List<T>,
    val selected: T,
    val onSelect: (T) -> Unit
)

/** Radio buttons, one per option. */
@Composable
fun <T : Enum<T>> ChoiceList(choice: Choice<T>) {
    Column(Modifier.selectableGroup()) {
        for (option in choice.options) {
            val isSelected = option == choice.selected
            ListItem(
                headlineContent = { Text(labelOf(option)) },
                leadingContent = { RadioButton(selected = isSelected, onClick = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.selectable(
                    selected = isSelected,
                    role = Role.RadioButton,
                    onClick = { choice.onSelect(option) }
                )
            )
        }
    }
}

/** A screen of its own for a choice with many options. */
@Composable
fun <T : Enum<T>> ChoiceScreen(@StringRes title: Int, choice: Choice<T>, onBack: () -> Unit) {
    SettingsPage(title, onBack) { ChoiceList(choice) }
}

/** A row that shows the chosen option and opens a dialog with the others. */
@Composable
fun <T : Enum<T>> ChoiceRow(@StringRes label: Int, choice: Choice<T>) {
    var open by rememberSaveable { mutableStateOf(false) }
    ValueRow(label, labelOf(choice.selected), onClick = { open = true })
    if (open) {
        val closing = choice.copy(onSelect = { picked ->
            choice.onSelect(picked)
            open = false
        })
        ChoiceDialog(label, closing, onDismiss = { open = false })
    }
}

@Composable
private fun <T : Enum<T>> ChoiceDialog(
    @StringRes title: Int,
    choice: Choice<T>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { ChoiceList(choice) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_cancel)) }
        }
    )
}
