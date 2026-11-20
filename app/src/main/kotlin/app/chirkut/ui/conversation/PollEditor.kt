package app.chirkut.ui.conversation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.Spacing

private const val NO_OPTION = ""

/** A sheet for writing a poll. Send hands the finished poll to onSend. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PollEditor(onSend: (PollContent) -> Unit, onDismiss: () -> Unit) {
    val draft = remember { PollDraft() }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = Spacing.dp16),
            verticalArrangement = Arrangement.spacedBy(Spacing.dp8)
        ) {
            InputField(
                value = draft.question,
                onChange = { draft.question = it },
                label = R.string.media_poll_question
            )
            for (index in draft.options.indices) OptionField(index, draft)
            if (draft.canAdd) {
                TextButton(onClick = { draft.options += NO_OPTION }) {
                    Text(stringResource(R.string.media_poll_add_option))
                }
            }
            Button(
                onClick = { onSend(draft.toContent()) },
                enabled = draft.ready,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(stringResource(R.string.conversation_send))
            }
        }
    }
}

@Composable
private fun OptionField(index: Int, draft: PollDraft) {
    OutlinedTextField(
        value = draft.options[index],
        onValueChange = { draft.options[index] = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.media_poll_option, index + 1)) },
        singleLine = true,
        trailingIcon = {
            if (draft.canRemove) {
                IconButton(onClick = { draft.options.removeAt(index) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.media_poll_remove_option)
                    )
                }
            }
        },
        colors = inputColors()
    )
}
