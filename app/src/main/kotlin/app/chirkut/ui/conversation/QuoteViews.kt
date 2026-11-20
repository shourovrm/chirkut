package app.chirkut.ui.conversation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.ui.theme.Spacing

private const val QUOTE_LINES = 2

/** The message being answered: a bar, the author and the start of the text. */
@Composable
fun QuotePreview(quote: Quote, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .height(IntrinsicSize.Min)
            .background(colors.surfaceContainerHigh, MaterialTheme.shapes.small)
    ) {
        Box(
            Modifier
                .width(Spacing.dp4)
                .fillMaxHeight()
                .background(colors.primary)
        )
        Column(modifier = Modifier.padding(Spacing.dp8)) {
            Text(
                text = quote.author ?: stringResource(R.string.media_you),
                style = MaterialTheme.typography.labelMedium,
                color = colors.primary,
                maxLines = 1
            )
            Text(
                text = quote.text,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = QUOTE_LINES,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** The strip above the composer while a reply is being written. */
@Composable
fun ReplyStrip(quote: Quote, onClose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.dp8),
        verticalAlignment = Alignment.CenterVertically
    ) {
        QuotePreview(quote, Modifier.weight(1f))
        IconButton(onClick = onClose) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.conversation_close)
            )
        }
    }
}
