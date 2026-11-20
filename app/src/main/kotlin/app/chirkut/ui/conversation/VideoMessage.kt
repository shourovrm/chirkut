package app.chirkut.ui.conversation

import android.net.Uri
import android.view.SurfaceView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import app.chirkut.R
import app.chirkut.media.videoPoster
import app.chirkut.ui.theme.ConversationSizes
import app.chirkut.ui.theme.MediaSizes
import app.chirkut.ui.theme.Spacing
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val DEFAULT_RATIO = 16f / 9f

/** A video in a chat: its first picture with a Play button, which plays it in place. */
@Composable
fun VideoMessage(content: VideoContent, state: ConversationState) {
    val file = rememberOpenedFile(state, content.file, content.remote)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.dp4)) {
        if (file == null) {
            ImageBlock(R.drawable.ic_videocam, ConversationSizes.photoHeight)
        } else {
            VideoScreen(file)
        }
        Text(text = content.duration, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun VideoScreen(file: File) {
    val poster = rememberPoster(file)
    var started by remember(file) { mutableStateOf(false) }
    val ratio = poster?.let { it.width.toFloat() / it.height } ?: DEFAULT_RATIO
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = MediaSizes.photoMaxHeight)
            .aspectRatio(ratio)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        if (started) {
            PlayingVideo(file)
        } else {
            Poster(poster) { started = true }
        }
    }
}

@Composable
private fun Poster(poster: ImageBitmap?, onPlay: () -> Unit) {
    Box(Modifier.fillMaxSize().clickable(onClick = onPlay), contentAlignment = Alignment.Center) {
        if (poster != null) {
            Image(
                bitmap = poster,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_play_arrow),
            contentDescription = stringResource(R.string.media_play)
        )
    }
}

// The player exists only once the person presses Play, so a list of videos holds none.
@Composable
private fun PlayingVideo(file: File) {
    val context = LocalContext.current
    val player = remember(file) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            prepare()
            play()
        }
    }
    var playing by remember(player) { mutableStateOf(true) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { SurfaceView(it).also(player::setVideoSurfaceView) },
            modifier = Modifier.fillMaxSize()
        )
        IconButton(onClick = { if (playing) player.pause() else player.play() }) {
            val icon = if (playing) R.drawable.ic_pause else R.drawable.ic_play_arrow
            val label = if (playing) R.string.media_pause else R.string.media_play
            Icon(painter = painterResource(icon), contentDescription = stringResource(label))
        }
    }
}

@Composable
private fun rememberPoster(file: File): ImageBitmap? {
    val poster = produceState<ImageBitmap?>(null, file) {
        value = withContext(Dispatchers.IO) { videoPoster(file)?.asImageBitmap() }
    }
    return poster.value
}
