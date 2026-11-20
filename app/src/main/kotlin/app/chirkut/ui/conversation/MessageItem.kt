package app.chirkut.ui.conversation

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.AvatarColors
import app.chirkut.ui.theme.ConversationSizes
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

private const val SELECTED_ALPHA = 0.12f

/** One row of the list: the message, on the right when it is the reader's own. */
@Composable
fun MessageItem(message: ChatMessage, state: ConversationState) {
    val own = message.sender == null
    val selected = message.id in state.selectedIds
    val band = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = SELECTED_ALPHA)
    } else {
        Color.Transparent
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(band)
            .combinedClickable(
                onClick = { state.tap(message) },
                onLongClick = { state.toggle(message.id) }
            )
            .padding(horizontal = Spacing.dp16, vertical = Spacing.dp4),
        horizontalArrangement = if (own) Arrangement.End else Arrangement.Start
    ) {
        Bubble(message, own, state)
    }
}

@Composable
private fun Bubble(message: ChatMessage, own: Boolean, state: ConversationState) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.widthIn(max = ConversationSizes.bubbleMaxWidth),
        shape = MaterialTheme.shapes.small,
        color = if (own) colors.primaryContainer else colors.surfaceContainerLowest,
        contentColor = if (own) colors.onPrimaryContainer else colors.onSurface
    ) {
        Column(modifier = Modifier.padding(Spacing.dp8)) {
            message.sender?.let { SenderName(it) }
            MessageBody(message.content, state)
            TimeAndTick(message, own)
        }
    }
}

@Composable
private fun ColumnScope.TimeAndTick(message: ChatMessage, own: Boolean) {
    Row(
        modifier = Modifier.align(Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp4)
    ) {
        Text(
            text = message.time,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (own) DeliveryTick(message.delivery)
    }
}

// One tick when the message is sent, two in the accent colour once it is read.
@Composable
private fun DeliveryTick(delivery: Delivery) {
    val read = delivery == Delivery.Read
    val colors = MaterialTheme.colorScheme
    val label = if (read) R.string.media_read else R.string.media_sent
    Icon(
        painter = painterResource(if (read) R.drawable.ic_done_all else R.drawable.ic_check),
        contentDescription = stringResource(label),
        modifier = Modifier.size(Sizes.inlineIcon),
        tint = if (read) colors.primary else colors.onSurfaceVariant
    )
}

@Composable
private fun SenderName(sender: Sender) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp4)
    ) {
        Box(
            Modifier
                .size(ConversationSizes.senderMark)
                .background(AvatarColors[sender.colorIndex % AvatarColors.size])
        )
        Text(
            text = sender.name,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MessageBody(content: MessageContent, state: ConversationState) {
    val openLink = { address: String -> state.linkToOpen = address }
    when (content) {
        is TextContent -> TextMessage(content, openLink)
        is ReplyContent -> ReplyMessage(content, openLink)
        is PhotoContent -> PhotoMessage(content)
        is FileContent -> FileMessage(content)
        is VoiceContent -> VoiceMessage(content, state.player)
        is PollContent -> PollMessage(content)
        is LinkContent -> LinkMessage(content)
    }
}
