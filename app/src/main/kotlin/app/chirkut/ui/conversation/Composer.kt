package app.chirkut.ui.conversation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.Spacing

/** The row under the messages: attach, the text field, and voice note or send. */
@Composable
fun Composer(onSend: (String) -> Unit, modifier: Modifier = Modifier) {
    var text by rememberSaveable { mutableStateOf(NO_TEXT) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(Spacing.dp8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        BarIconButton(R.drawable.ic_add, R.string.conversation_attach, onClick = {})
        MessageField(text, onChange = { text = it }, modifier = Modifier.weight(1f))
        if (text.isBlank()) {
            ComposerButton(R.drawable.ic_mic, R.string.conversation_voice_note, onClick = {})
        } else {
            ComposerButton(R.drawable.ic_send, R.string.conversation_send) {
                onSend(text.trim())
                text = NO_TEXT
            }
        }
    }
}

@Composable
private fun MessageField(value: String, onChange: (String) -> Unit, modifier: Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier,
        placeholder = { Text(stringResource(R.string.conversation_message_hint)) },
        maxLines = MAX_FIELD_LINES,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    )
}

@Composable
private fun ComposerButton(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    onClick: () -> Unit
) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(Spacing.dp56),
        shape = MaterialTheme.shapes.large
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(label)
        )
    }
}

private const val MAX_FIELD_LINES = 4
private const val NO_TEXT = ""
