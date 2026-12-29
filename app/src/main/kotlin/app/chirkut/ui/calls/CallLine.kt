package app.chirkut.ui.calls

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import app.chirkut.R
import app.chirkut.sample.CallDirection
import app.chirkut.storage.CallFailure
import app.chirkut.storage.CallHistoryEntry
import app.chirkut.storage.CallWay
import app.chirkut.ui.conversation.Outgoing
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

/** True when the two people talked. */
val CallHistoryEntry.connected: Boolean get() = timing.durationSeconds > 0

fun CallHistoryEntry.direction(): CallDirection = when {
    timing.missed -> CallDirection.Missed
    kind.way == CallWay.Incoming -> CallDirection.Incoming
    else -> CallDirection.Outgoing
}

/** How long a call lasted, or why nobody talked. */
fun CallHistoryEntry.lengthOrReason(context: Context): String =
    if (connected) formatCallLength(timing.durationSeconds) else context.getString(noTalkLabel())

/** How a call went: [kind] and its length, such as Voice call, 0:28, or why nobody talked. */
fun CallHistoryEntry.resultText(context: Context, @StringRes kind: Int): String {
    val result = lengthOrReason(context)
    if (!connected) return result
    return context.getString(R.string.call_result, context.getString(kind), result)
}

@StringRes
private fun CallHistoryEntry.noTalkLabel(): Int = when {
    timing.missed -> R.string.call_info_missed
    failure != null -> failureLabel(failure)
    // Answered without the phones reaching each other, or a call from an older version.
    else -> R.string.call_info_not_connected
}

@StringRes
fun failureLabel(failure: CallFailure): Int = when (failure) {
    CallFailure.NoAnswer -> R.string.call_no_answer
    CallFailure.NotReached -> R.string.call_not_reached
}

@StringRes
fun CallHistoryEntry.kindLabel(): Int =
    if (kind.video) R.string.action_video_call else R.string.call_voice

/** The arrow that says which way a call went. A missed one is red. */
@Composable
fun CallArrow(direction: CallDirection, modifier: Modifier = Modifier) {
    val icon = when (direction) {
        CallDirection.Outgoing -> R.drawable.ic_call_made
        CallDirection.Incoming -> R.drawable.ic_call_received
        CallDirection.Missed -> R.drawable.ic_call_missed
    }
    val tint = if (direction == CallDirection.Missed) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Icon(painterResource(icon), contentDescription = null, modifier = modifier, tint = tint)
}

/** A line about a call, after its arrow. */
@Composable
fun CallLine(direction: CallDirection, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp4)
    ) {
        CallArrow(direction, Modifier.size(Sizes.inlineIcon))
        Text(text)
    }
}
