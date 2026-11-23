package app.chirkut.ui.conversation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.media.VoiceRecorder
import app.chirkut.media.formatDuration
import app.chirkut.ui.theme.MediaSizes
import app.chirkut.ui.theme.Spacing
import kotlinx.coroutines.delay

private const val SAMPLE_INTERVAL_MS = 100L

// Bars shown while recording: three seconds at ten readings a second.
private const val LIVE_BAR_COUNT = 30

/**
 * The microphone button. Holding it records, releasing sends, sliding left and releasing
 * cancels. The first press asks for the microphone permission and records nothing.
 */
@Composable
fun VoiceNoteButton(state: ConversationState) {
    val context = LocalContext.current
    val askForMicrophone = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (!granted) state.notice = R.string.media_microphone_off }
    Box(
        modifier = Modifier
            .size(Spacing.dp56)
            .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.large)
            .pointerInput(Unit) {
                val slide = MediaSizes.slideToCancel.toPx()
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    val started = startRecording(context, state) { askForMicrophone.launch(it) }
                    if (!started) return@awaitEachGesture
                    if (slideLeft() < -slide) state.recorder.cancel() else finishRecording(state)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_mic),
            contentDescription = stringResource(R.string.conversation_voice_note),
            tint = MaterialTheme.colorScheme.onPrimary
        )
    }
}

// False when nothing was started: the permission is being asked for, or the microphone is busy.
private fun startRecording(
    context: Context,
    state: ConversationState,
    askForMicrophone: (String) -> Unit
): Boolean {
    val granted = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO)
    if (granted != PackageManager.PERMISSION_GRANTED) {
        askForMicrophone(Manifest.permission.RECORD_AUDIO)
        return false
    }
    val started = state.recorder.start(context)
    if (!started) state.notice = R.string.media_cannot_record
    return started
}

private fun finishRecording(state: ConversationState) {
    state.recorder.finish()?.let { state.sendVoice(it) }
}

// Waits for the finger to lift and returns how far it moved sideways, left being negative.
private suspend fun AwaitPointerEventScope.slideLeft(): Float {
    var travel = 0f
    do {
        val change = awaitPointerEvent().changes.first()
        travel += change.positionChange().x
    } while (change.pressed)
    return travel
}

/** Replaces the attach button and the field while recording: a dot, the time and Cancel. */
@Composable
fun RowScope.RecordingBar(recorder: VoiceRecorder) {
    LaunchedEffect(recorder) {
        while (true) {
            delay(SAMPLE_INTERVAL_MS)
            recorder.sample()
        }
    }
    Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        Box(
            Modifier
                .size(MediaSizes.recordingDot)
                .background(MaterialTheme.colorScheme.error, CircleShape)
        )
        Text(
            text = formatDuration(recorder.seconds),
            style = MaterialTheme.typography.titleMedium
        )
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            LiveWaveform(recorder.recentBars(LIVE_BAR_COUNT))
        }
        TextButton(onClick = recorder::cancel) {
            Text(stringResource(R.string.conversation_cancel))
        }
    }
}
