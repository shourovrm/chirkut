package app.chirkut.ui.conversation

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.messaging.LinkCard
import app.chirkut.ui.theme.ConversationSizes
import app.chirkut.ui.theme.Spacing

private const val TITLE_LINES = 2

/** The card of a link: its picture, title and site. A tap opens the link like the text does. */
@Composable
fun LinkCardView(card: LinkCard, onLink: (String) -> Unit) {
    val picture = remember(card.picture) { card.picture?.let(::decodePicture) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onLink(card.url) },
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column {
            picture?.let {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = ConversationSizes.previewHeight),
                    contentScale = ContentScale.Crop
                )
            }
            Column(Modifier.padding(Spacing.dp8)) {
                Text(
                    text = card.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = TITLE_LINES,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = card.site,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// A picture that does not decode leaves the card with its words only.
private fun decodePicture(base64: String): ImageBitmap? {
    val bytes = Base64.decode(base64, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}
