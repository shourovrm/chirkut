package app.chirkut.ui.conversation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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

/** The area under the messages: reply and photo previews, then the field and one button. */
@Composable
fun Composer(state: ConversationState, modifier: Modifier = Modifier) {
    var text by rememberSaveable { mutableStateOf(NO_TEXT) }
    Column(modifier = modifier.fillMaxWidth()) {
        state.replyingTo?.let { ReplyStrip(it, onClose = { state.replyingTo = null }) }
        state.draftPhoto?.let { PhotoDraft(it.file, onRemove = { state.draftPhoto = null }) }
        if (state.recorder.recording) {
            RecordingCard(state)
            return@Column
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.dp8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
        ) {
            MessageField(text, state, onChange = { text = it })
            if (text.isBlank() && state.draftPhoto == null) {
                VoiceNoteButton(state)
            } else {
                SendButton {
                    send(state, text.trim())
                    text = NO_TEXT
                }
            }
        }
    }
}

private fun send(state: ConversationState, text: String) {
    if (state.draftPhoto == null) state.send(text) else state.sendPhoto(text)
}

// Attach stands inside the field, and the camera with it until something is written.
@Composable
private fun RowScope.MessageField(
    value: String,
    state: ConversationState,
    onChange: (String) -> Unit
) {
    val captioning = state.draftPhoto != null
    val hint = if (captioning) R.string.media_caption_hint else R.string.conversation_message_hint
    val openCamera = rememberCamera(state)
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.weight(1f),
        placeholder = { Text(stringResource(hint)) },
        leadingIcon = {
            BarIconButton(R.drawable.ic_add, R.string.conversation_attach) {
                state.attaching = true
            }
        },
        trailingIcon = if (value.isEmpty() && !captioning) {
            { BarIconButton(R.drawable.ic_photo_camera, R.string.media_camera, openCamera) }
        } else {
            null
        },
        maxLines = MAX_FIELD_LINES,
        colors = inputColors()
    )
}

@Composable
private fun SendButton(onClick: () -> Unit) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(Spacing.dp56),
        shape = MaterialTheme.shapes.large
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_send),
            contentDescription = stringResource(R.string.conversation_send)
        )
    }
}

private const val MAX_FIELD_LINES = 4
private const val NO_TEXT = ""
