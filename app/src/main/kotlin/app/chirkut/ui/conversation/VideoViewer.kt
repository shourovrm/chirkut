package app.chirkut.ui.conversation

import android.net.Uri
import android.view.SurfaceView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import app.chirkut.R
import app.chirkut.media.formatDuration
import app.chirkut.ui.components.FullScreenViewer
import app.chirkut.ui.components.ViewerButton
import app.chirkut.ui.components.ViewerScrim
import app.chirkut.ui.theme.Spacing
import java.io.File
import kotlinx.coroutines.delay

private const val POSITION_UPDATE_MILLIS = 200L

/** A video in full, which plays at once. The [file] is null while it is fetched. */
@Composable
fun VideoViewer(file: File?, onClose: () -> Unit, onShare: () -> Unit) {
    FullScreenViewer(onClose, onShare) {
        if (file == null) {
            CircularProgressIndicator()
        } else {
            val playback = rememberPlayback(file)
            VideoPicture(playback)
            VideoControls(playback, Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun rememberPlayback(file: File): VideoPlayback {
    val context = LocalContext.current
    val playback = remember(file) {
        val player = ExoPlayer.Builder(context).build()
        VideoPlayback(player).also(player::addListener)
    }
    DisposableEffect(playback) {
        playback.player.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
        playback.player.prepare()
        playback.player.play()
        onDispose { playback.player.release() }
    }
    LifecycleResumeEffect(playback) {
        onPauseOrDispose { playback.player.pause() }
    }
    LaunchedEffect(playback.playing) {
        while (playback.playing) {
            playback.readPosition()
            delay(POSITION_UPDATE_MILLIS)
        }
    }
    return playback
}

@Composable
private fun VideoPicture(playback: VideoPlayback) {
    val shape = playback.ratio?.let { Modifier.aspectRatio(it) } ?: Modifier.fillMaxSize()
    AndroidView(
        factory = { context ->
            SurfaceView(context).apply {
                keepScreenOn = true
                playback.player.setVideoSurfaceView(this)
            }
        },
        modifier = shape
    )
}

@Composable
private fun VideoControls(playback: VideoPlayback, modifier: Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(ViewerScrim)
            .navigationBarsPadding()
            .padding(Spacing.dp8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        val icon = if (playback.playing) R.drawable.ic_pause else R.drawable.ic_play_arrow
        val label = if (playback.playing) R.string.media_pause else R.string.media_play
        ViewerButton(icon, label, playback::toggle)
        Slider(
            value = playback.position.toFloat(),
            onValueChange = { playback.seek(it.toLong()) },
            modifier = Modifier.weight(1f),
            valueRange = 0f..playback.length.coerceAtLeast(1L).toFloat()
        )
        Text(
            text = formatDuration(playback.playedSeconds),
            color = Color.White,
            style = MaterialTheme.typography.labelMedium
        )
    }
}
