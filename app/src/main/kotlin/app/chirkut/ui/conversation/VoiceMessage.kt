package app.chirkut.ui.conversation

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.media.formatDuration
import app.chirkut.ui.theme.ConversationSizes
import app.chirkut.ui.theme.Spacing

private const val UNPLAYED_ALPHA = 0.38f

/**
 * A voice note: a play or pause button, the waveform that fills as it plays and can be tapped
 * or dragged to jump, and the length, or the time played while the note is loaded.
 */
@Composable
fun VoiceMessage(content: VoiceContent, state: ConversationState) {
    val player = state.player
    val file = rememberOpenedFile(state, content.file, content.remote)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        PlayButton(player.isPlaying(file), enabled = file != null) {
            if (file != null) player.toggle(file)
        }
        val loaded = file != null && player.file == file
        Waveform(content.waveform, player.progressOf(file)) { fraction ->
            if (file != null) player.seek(file, fraction)
        }
        val time = if (loaded) formatDuration(player.playedSeconds) else content.duration
        Text(text = time, style = MaterialTheme.typography.labelSmall)
    }
}

// A sample voice note has no recording, so its button is off.
@Composable
private fun PlayButton(playing: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val icon = if (playing) R.drawable.ic_pause else R.drawable.ic_play_arrow
    val label = if (playing) R.string.media_pause else R.string.conversation_play
    FilledIconButton(onClick = onClick, enabled = enabled) {
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(label)
        )
    }
}

@Composable
private fun Waveform(bars: List<Float>, progress: Float, onSeek: (fraction: Float) -> Unit) {
    val played = (progress * bars.size).toInt()
    val color = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .height(ConversationSizes.waveformHeight)
            .pointerInput(onSeek) {
                detectTapGestures { onSeek(fractionAt(it.x, size.width)) }
            }
            .pointerInput(onSeek) {
                detectHorizontalDragGestures { change, _ ->
                    onSeek(fractionAt(change.position.x, size.width))
                }
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ConversationSizes.waveformBar)
    ) {
        bars.forEachIndexed { index, bar ->
            Box(
                Modifier
                    .width(ConversationSizes.waveformBar)
                    .fillMaxHeight(bar)
                    .background(if (index < played) color else color.copy(alpha = UNPLAYED_ALPHA))
            )
        }
    }
}

private fun fractionAt(x: Float, width: Int): Float = (x / width).coerceIn(0f, 1f)

/** The bars of a paused recording, filling as it is listened to. */
@Composable
fun PlaybackBars(bars: List<Float>, progress: Float) = Waveform(bars, progress) {}

/** The bars of the voice being recorded, moving left as new sound comes in. */
@Composable
fun LiveWaveform(bars: List<Float>) {
    val color = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier.height(ConversationSizes.waveformHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ConversationSizes.waveformBar)
    ) {
        for (bar in bars) {
            Box(
                Modifier
                    .width(ConversationSizes.waveformBar)
                    .fillMaxHeight(bar)
                    .background(color)
            )
        }
    }
}
