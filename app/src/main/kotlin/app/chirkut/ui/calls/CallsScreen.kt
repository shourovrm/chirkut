package app.chirkut.ui.calls

import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.sample.CallDirection
import app.chirkut.sample.CallRecord
import app.chirkut.storage.CallHistoryEntry
import app.chirkut.ui.call.LocalCallCenter
import app.chirkut.ui.call.rememberCallPermissions
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.components.PersonAvatar
import app.chirkut.ui.start.rememberCommunityService
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing
import java.time.LocalDateTime

/**
 * The Calls tab: the history of calls in the community that is shown. A tap on a row opens the
 * call info of that person; the button at its end calls them back.
 */
@Composable
fun CallsScreen(onOpenCall: (memberKey: String) -> Unit, modifier: Modifier = Modifier) {
    val center = LocalCallCenter.current ?: return
    val service = rememberCommunityService()
    val entries by remember(service) { service.database.callHistory().observeAll() }
        .collectAsState(initial = emptyList())
    val now = LocalDateTime.now()
    val yesterday = stringResource(R.string.calls_yesterday)
    var chosen by remember { mutableStateOf<CallHistoryEntry?>(null) }
    val askPermissions = rememberCallPermissions { granted ->
        chosen?.let { entry ->
            val video = entry.kind.video && granted.camera
            val memberKey = entry.who.memberKey.hexToByteArray()
            if (granted.microphone) center.startCall(listOf(memberKey), video)
        }
    }
    LazyColumn(modifier) {
        items(entries, key = { it.id }) { entry ->
            val record = entry.toRecord(now, yesterday)
            CallRow(
                record,
                onOpen = { onOpenCall(entry.who.memberKey) },
                onCall = {
                    chosen = entry
                    askPermissions(entry.kind.video)
                }
            )
        }
    }
}

@Composable
private fun CallRow(call: CallRecord, onOpen: () -> Unit, onCall: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onOpen),
        headlineContent = { Text(call.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = { DirectionAndTime(call) },
        leadingContent = {
            PersonAvatar(call.memberKey, Sizes.avatar) { Avatar(call.initials, call.colorIndex) }
        },
        trailingContent = { CallBackButton(call.video, onCall) }
    )
}

@Composable
internal fun DirectionAndTime(call: CallRecord) {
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
