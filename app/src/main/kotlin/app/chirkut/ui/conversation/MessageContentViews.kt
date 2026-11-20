package app.chirkut.ui.conversation

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import app.chirkut.R
import app.chirkut.ui.theme.ConversationSizes
import app.chirkut.ui.theme.Spacing

@Composable
fun TextMessage(content: TextContent) {
    Text(text = content.text, style = MaterialTheme.typography.bodyLarge)
}

@Composable
fun PhotoMessage(content: PhotoContent) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.dp4)) {
        ImageBlock(R.drawable.ic_image, ConversationSizes.photoHeight)
        content.caption?.let { Text(text = it, style = MaterialTheme.typography.bodyLarge) }
    }
}

@Composable
fun FileMessage(content: FileContent) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.dp8)) {
        ImageBlock(R.drawable.ic_description, ConversationSizes.previewHeight)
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

// Photos, file pages and link thumbnails have no picture yet: a block with an icon.
@Composable
private fun ImageBlock(@DrawableRes icon: Int, height: Dp) {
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
