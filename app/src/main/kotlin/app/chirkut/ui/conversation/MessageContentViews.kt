package app.chirkut.ui.conversation

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import app.chirkut.R
import app.chirkut.ui.theme.ConversationSizes
import app.chirkut.ui.theme.MediaSizes
import app.chirkut.ui.theme.Spacing
import java.io.File

private const val PDF_EXTENSION = "pdf"

@Composable
fun TextMessage(content: TextContent, onLink: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.dp4)) {
        content.link?.let { LinkCardView(it, onLink) }
        Text(text = linkedText(content.text, onLink), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun ReplyMessage(content: ReplyContent, onLink: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.dp4)) {
        QuotePreview(content.quote)
        TextMessage(TextContent(content.text), onLink)
    }
}

@Composable
fun PhotoMessage(content: PhotoContent, state: ConversationState) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.dp4)) {
        PhotoPicture(rememberOpenedFile(state, content.file, content.remote))
        content.caption?.let { Text(text = it, style = MaterialTheme.typography.bodyLarge) }
    }
}

// The width a picture can have inside a bubble, in pixels.
@Composable
private fun pictureWidthPixels(): Int =
    with(LocalDensity.current) { (ConversationSizes.bubbleMaxWidth - Spacing.dp16).roundToPx() }

// A sample photo has no file and shows a block with an icon.
@Composable
private fun PhotoPicture(file: File?) {
    val image = file?.let { rememberPhoto(it, pictureWidthPixels()) }
    if (image == null) {
        ImageBlock(R.drawable.ic_image, ConversationSizes.photoHeight)
        return
    }
    Image(
        bitmap = image,
        contentDescription = stringResource(R.string.media_photo),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = MediaSizes.photoMaxHeight)
            .clip(MaterialTheme.shapes.small),
        contentScale = ContentScale.FillWidth
    )
}

@Composable
fun FileMessage(content: FileContent, state: ConversationState) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.dp8)) {
        FilePreview(pdfOrNull(content, state))
        Column {
            Text(text = content.name, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = content.details,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Only a PDF is fetched for its preview; any other received file waits until it is opened.
@Composable
private fun pdfOrNull(content: FileContent, state: ConversationState): File? {
    val isPdf = content.name.endsWith(PDF_EXTENSION, ignoreCase = true)
    return rememberOpenedFile(state, content.file, if (isPdf) content.remote else null)
}

// A PDF shows its first page. Other files, and sample files, show a block with an icon.
@Composable
private fun FilePreview(file: File?) {
    val page = if (file != null && file.extension.equals(PDF_EXTENSION, ignoreCase = true)) {
        rememberPdfPage(file, pictureWidthPixels())
    } else {
        null
    }
    if (page == null) {
        ImageBlock(R.drawable.ic_description, ConversationSizes.previewHeight)
        return
    }
    Image(
        bitmap = page,
        contentDescription = null,
        modifier = Modifier
            .fillMaxWidth()
            .height(ConversationSizes.previewHeight)
            .clip(MaterialTheme.shapes.small),
        contentScale = ContentScale.Crop,
        alignment = Alignment.TopCenter
    )
}

@Composable
fun UnknownMessage() {
    Text(
        text = stringResource(R.string.media_unknown_message),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
fun LinkMessage(content: LinkContent) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.dp4)) {
        ImageBlock(R.drawable.ic_image, ConversationSizes.thumbnailHeight)
        Text(text = content.title, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = content.site,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = content.address,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline
        )
    }
}

// Sample photos, files and link thumbnails have no picture: a block with an icon.
@Composable
internal fun ImageBlock(@DrawableRes icon: Int, height: Dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.small),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
