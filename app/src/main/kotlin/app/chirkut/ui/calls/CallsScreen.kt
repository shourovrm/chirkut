package app.chirkut.ui.calls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.sample.CallDirection
import app.chirkut.sample.CallRecord
import app.chirkut.sample.SampleData
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

@Composable
fun CallsScreen(onCall: (CallRecord) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(modifier) {
        items(SampleData.calls) { call -> CallRow(call, onCall = { onCall(call) }) }
    }
}

@Composable
private fun CallRow(call: CallRecord, onCall: () -> Unit) {
    ListItem(
        headlineContent = { Text(call.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = { DirectionAndTime(call) },
        leadingContent = { Avatar(call.initials, call.colorIndex) },
        trailingContent = { CallBackButton(call.video, onCall) }
    )
}

@Composable
private fun DirectionAndTime(call: CallRecord) {
    val icon = when (call.direction) {
        CallDirection.Outgoing -> R.drawable.ic_call_made
        CallDirection.Incoming -> R.drawable.ic_call_received
        CallDirection.Missed -> R.drawable.ic_call_missed
    }
    val tint = if (call.direction == CallDirection.Missed) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp4)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(Sizes.inlineIcon),
            tint = tint
        )
        Text(call.time)
    }
}

@Composable
private fun CallBackButton(video: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        if (video) {
            Icon(
                painter = painterResource(R.drawable.ic_videocam),
                contentDescription = stringResource(R.string.action_video_call)
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_call),
                contentDescription = stringResource(R.string.action_call)
            )
        }
    }
}
