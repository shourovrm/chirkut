package app.chirkut.ui.conversation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.media.videoPoster
import app.chirkut.ui.components.ViewerScrim
import app.chirkut.ui.theme.ConversationSizes
import app.chirkut.ui.theme.MediaSizes
import app.chirkut.ui.theme.Spacing
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val DEFAULT_RATIO = 16f / 9f

/** A video in a chat: its first picture under a Play sign. A tap opens it in full. */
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
    val ratio = poster?.let { it.width.toFloat() / it.height } ?: DEFAULT_RATIO
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = MediaSizes.photoMaxHeight)
            .aspectRatio(ratio)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Poster(poster)
    }
}

@Composable
private fun Poster(poster: ImageBitmap?) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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
            contentDescription = stringResource(R.string.media_play),
            modifier = Modifier.background(ViewerScrim, CircleShape).padding(Spacing.dp8),
            tint = Color.White
        )
    }
}

@Composable
private fun rememberPoster(file: File): ImageBitmap? {
    val poster = produceState<ImageBitmap?>(null, file) {
        value = withContext(Dispatchers.IO) { videoPoster(file)?.asImageBitmap() }
    }
    return poster.value
}
