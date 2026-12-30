package app.chirkut.ui.conversation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.sample.CallDirection
import app.chirkut.storage.CallHistoryEntry
import app.chirkut.ui.calls.CallLine
import app.chirkut.ui.calls.direction
import app.chirkut.ui.calls.kindLabel
import app.chirkut.ui.calls.resultText
import app.chirkut.ui.chats.formatClock
import app.chirkut.ui.components.dayLabel
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

private const val UPSIDE_DOWN = 180f

/** The day of the messages and calls under it. */
@Composable
fun DayItem(row: DayRow) {
    QuietLine {
        Text(dayLabel(row.day), style = MaterialTheme.typography.labelMedium)
    }
}

/** A call in the middle of the chat: its kind and how long it ran or why nobody talked. */
@Composable
fun CallItem(call: CallHistoryEntry) {
    val result = call.resultText(LocalContext.current, call.kindLabel())
    val time = formatClock(call.timing.startedAtMillis)
    QuietLine {
        CallLine(call.direction(), stringResource(R.string.call_tile_label, result, time))
    }
}

/** Answered calls in a row as one line, which a tap opens and closes. */
@Composable
fun FoldedCallsItem(row: FoldedCallsRow, onToggle: () -> Unit) {
    QuietLine(Modifier.clickable(onClick = onToggle)) {
        Icon(
            painter = painterResource(R.drawable.ic_call),
            contentDescription = null,
            modifier = Modifier.size(Sizes.inlineIcon)
        )
        Text(
            stringResource(
                R.string.calls_folded,
                row.calls.size,
                formatClock(row.calls.first().timing.startedAtMillis),
                formatClock(row.calls.last().timing.startedAtMillis)
            )
        )
        Icon(
            painter = painterResource(R.drawable.ic_expand_more),
            contentDescription = null,
            modifier = Modifier
                .size(Sizes.inlineIcon)
                .rotate(if (row.open) UPSIDE_DOWN else 0f)
        )
    }
}

/** Missed calls in a row: the one kind of call that asks for something, so it stands out. */
@Composable
fun MissedCallsItem(row: MissedCallsRow, link: ChatLink) {
    val callBack = rememberChatCall(link)
    val latest = row.calls.last()
    val count = row.calls.size
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            Row(
                modifier = Modifier.padding(start = Spacing.dp16, end = Spacing.dp4),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val missed = pluralStringResource(R.plurals.calls_missed, count, count)
                val time = formatClock(latest.timing.startedAtMillis)
                ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                    CallLine(
                        CallDirection.Missed,
                        stringResource(R.string.call_tile_label, missed, time)
                    )
                }
                if (rememberDeletedCommunity() == null) {
                    TextButton(onClick = { callBack(latest.kind.video) }) {
                        Text(stringResource(R.string.call_back))
                    }
                }
            }
        }
    }
}

// A line in the middle of the chat that is not a message.
@Composable
private fun QuietLine(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.dp16, vertical = Spacing.dp8),
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant
        ) {
            ProvideTextStyle(MaterialTheme.typography.bodyMedium, content)
        }
    }
}
