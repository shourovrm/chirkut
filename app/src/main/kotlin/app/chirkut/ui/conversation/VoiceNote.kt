package app.chirkut.ui.conversation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.Spacing
import java.io.IOException

private const val TAG = "VoiceNote"

/**
 * The microphone button. A tap starts a voice note, which then records without holding;
 * the recording card holds the rest. The first tap asks for the microphone permission.
 */
@Composable
fun VoiceNoteButton(state: ConversationState) {
    val context = LocalContext.current
    val askForMicrophone = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRecording(context, state)
        } else {
            state.notice =
                R.string.media_microphone_off
        }
    }
    FilledTonalIconButton(
        onClick = {
            val granted = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            if (granted == PackageManager.PERMISSION_GRANTED) {
                startRecording(context, state)
            } else {
                askForMicrophone.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        modifier = Modifier.size(Spacing.dp56),
        shape = MaterialTheme.shapes.large,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_mic),
            contentDescription = stringResource(R.string.conversation_voice_note)
        )
    }
}

private fun startRecording(context: Context, state: ConversationState) {
    if (!state.recorder.start(context)) state.notice = R.string.media_cannot_record
}

/** Ends the stretch being recorded; what was said so far can then be listened to. */
suspend fun ConversationState.pauseRecording(context: Context) {
    try {
        recorder.pause(context)
    } catch (e: IOException) {
        Log.w(TAG, "cannot keep the voice note", e)
        recorder.cancel()
        notice = R.string.media_cannot_record
    }
}

/** Ends the voice note and sends it. */
suspend fun ConversationState.sendRecording(context: Context) {
    player.stop()
    try {
        recorder.finish(context)?.let { sendVoice(it) }
    } catch (e: IOException) {
        Log.w(TAG, "cannot keep the voice note", e)
        recorder.cancel()
        notice = R.string.media_cannot_record
    }
}
