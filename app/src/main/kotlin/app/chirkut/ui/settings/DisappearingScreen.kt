package app.chirkut.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import app.chirkut.R
import app.chirkut.settings.DisappearAfter
import app.chirkut.ui.theme.Spacing

/** The time after which new chats delete their messages. Other asks for a number of days. */
@Composable
fun DisappearingScreen(access: SettingsAccess, nav: SettingsNav) {
    val settings = access.current
    SettingsPage(R.string.settings_disappearing, nav.back) {
        ChoiceList(
            Choice(DisappearAfter.entries, settings.disappearAfter) { picked ->
                access.change { it.copy(disappearAfter = picked) }
            }
        )
        if (settings.disappearAfter == DisappearAfter.Other) {
            OtherDays(settings.otherDisappearDays) { days ->
                access.change { it.copy(otherDisappearDays = days) }
            }
        }
    }
}

@Composable
private fun OtherDays(days: Int, onChange: (Int) -> Unit) {
    var text by rememberSaveable { mutableStateOf(days.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { typed ->
            text = typed.filter(Char::isDigit)
            val parsed = text.toIntOrNull()
            if (parsed != null && parsed > 0) onChange(parsed)
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.dp16),
        label = { Text(stringResource(R.string.settings_other_days)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    )
}
