package app.chirkut.ui.conversation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.media.formatDuration
import app.chirkut.ui.theme.MediaSizes
import app.chirkut.ui.theme.Spacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SAMPLE_INTERVAL_MS = 100L

// Bars shown while recording: three seconds at ten readings a second.
private const val LIVE_BAR_COUNT = 30

/** One round button of the card with its label under it. */
private class CardButton(
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
    val onClick: () -> Unit
)

/**
 * Replaces the message field while a voice note is open: the time in large figures, the
 * waveform, and Delete, Pause, Send; once paused, Listen and Go on take Pause's place.
 */
@Composable
fun RecordingCard(state: ConversationState) {
    val recorder = state.recorder
    SampleWhileRecording(state)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.dp8),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = Spacing.dp4
    ) {
        Column(
            modifier = Modifier.padding(Spacing.dp16),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.dp8)
        ) {
            Text(formatDuration(recorder.seconds), style = MaterialTheme.typography.displaySmall)
            RecordingStatus(recorder.paused)
            if (recorder.paused) {
                PlaybackBars(recorder.bars(), state.player.progressOf(recorder.kept))
            } else {
                LiveWaveform(recorder.recentBars(LIVE_BAR_COUNT))
            }
            CardButtons(state)
        }
    }
}

// Reads the time and the loudness while sound is being recorded.
@Composable
private fun SampleWhileRecording(state: ConversationState) {
    val recorder = state.recorder
    LaunchedEffect(recorder.paused) {
        while (!recorder.paused) {
            recorder.sample()
            delay(SAMPLE_INTERVAL_MS)
        }
    }
}

// Delete, then Pause or Listen and Go on, then Send.
@Composable
private fun CardButtons(state: ConversationState) {
    val recorder = state.recorder
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val middle = if (recorder.paused) {
        listOf(
            CardButton(R.drawable.ic_play_arrow, R.string.voice_listen) {
                recorder.kept?.let(state.player::toggle)
            },
            CardButton(R.drawable.ic_mic, R.string.voice_go_on) {
                state.player.stop()
                if (!recorder.goOn(context)) state.notice = R.string.media_cannot_record
            }
        )
    } else {
        listOf(
            CardButton(R.drawable.ic_pause, R.string.media_pause) {
                scope.launch { state.pauseRecording(context) }
            }
        )
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        RoundButton(
            CardButton(R.drawable.ic_delete, R.string.voice_delete) {
                state.player.stop()
                recorder.cancel()
            },
            primary = false
        )
        for (button in middle) RoundButton(button, primary = false)
        RoundButton(
            CardButton(R.drawable.ic_send, R.string.conversation_send) {
                scope.launch { state.sendRecording(context) }
            },
            primary = true
        )
    }
}

@Composable
private fun RecordingStatus(paused: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        if (!paused) {
            Box(
                Modifier.size(
                    MediaSizes.recordingDot
                ).background(MaterialTheme.colorScheme.error, CircleShape)
            )
        }
        val label = if (paused) R.string.voice_paused else R.string.voice_recording
        Text(
            stringResource(label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RoundButton(button: CardButton, primary: Boolean) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.dp4)
    ) {
        val icon = @Composable { Icon(painterResource(button.icon), contentDescription = null) }
        if (primary) {
            FilledIconButton(
                onClick = button.onClick,
                modifier = Modifier.size(Spacing.dp56),
                shape = CircleShape
            ) {
                icon()
            }
        } else {
            FilledTonalIconButton(
                onClick = button.onClick,
                modifier = Modifier.size(Spacing.dp56),
                shape = CircleShape
            ) {
                icon()
            }
        }
        Text(stringResource(button.label), style = MaterialTheme.typography.labelSmall)
    }
}
