package app.chirkut.ui.calls

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.call.CallPerson
import app.chirkut.storage.CallHistoryEntry
import app.chirkut.ui.call.LocalCallCenter
import app.chirkut.ui.call.rememberCallPermissions
import app.chirkut.ui.call.toParty
import app.chirkut.ui.chats.formatClock
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.components.PersonAvatar
import app.chirkut.ui.components.RowName
import app.chirkut.ui.components.SectionHeader
import app.chirkut.ui.components.dayLabel
import app.chirkut.ui.components.dayOf
import app.chirkut.ui.start.rememberCommunityService
import app.chirkut.ui.theme.Sizes

/**
 * The Calls tab: the calls in the community that is shown, by day. Repeated calls share a row.
 * A tap on a row opens the call info of that person; the button at its end calls them back.
 */
@Composable
fun CallsScreen(onOpenCall: (memberKey: String) -> Unit, modifier: Modifier = Modifier) {
    val center = LocalCallCenter.current ?: return
    val service = rememberCommunityService()
    val entries by remember(service) { service.database.callHistory().observeAll() }
        .collectAsState(initial = emptyList())
    var chosen by remember { mutableStateOf<CallHistoryEntry?>(null) }
    val askPermissions = rememberCallPermissions { granted ->
        chosen?.let { entry ->
            val video = entry.kind.video && granted.camera
            val memberKey = entry.who.memberKey.hexToByteArray()
            if (granted.microphone) center.startCall(listOf(memberKey), video)
        }
    }
    val onCall = { entry: CallHistoryEntry ->
        chosen = entry
        askPermissions(entry.kind.video)
    }
    val days = remember(entries) {
        groupCalls(entries).groupBy { dayOf(it.latest.timing.startedAtMillis) }
    }
    LazyColumn(modifier) {
        for ((day, groups) in days) {
            item(key = day.toString()) { SectionHeader(dayLabel(day)) }
            items(groups, key = { it.latest.id }) { group ->
                CallRow(
                    group,
                    onOpen = { onOpenCall(group.latest.who.memberKey) },
                    onCall = { onCall(group.latest) }
                )
            }
        }
    }
}

@Composable
private fun CallRow(group: CallGroup, onOpen: () -> Unit, onCall: () -> Unit) {
    val call = group.latest
    val party = CallPerson(call.who.memberKey.hexToByteArray(), call.who.name).toParty()
    val name = if (group.calls.size == 1) {
        party.name
    } else {
        stringResource(R.string.calls_repeated, party.name, group.calls.size)
    }
    val kind = if (call.kind.video) R.string.call_video else R.string.call_voice_short
    val line = stringResource(
        R.string.call_tile_label,
        call.resultText(LocalContext.current, kind),
        formatClock(call.timing.startedAtMillis)
    )
    ListItem(
        modifier = Modifier.clickable(onClick = onOpen),
        headlineContent = { RowName(name) },
        supportingContent = { CallLine(call.direction(), line) },
        leadingContent = {
            PersonAvatar(party.memberKey, Sizes.avatar) { Avatar(party.initials, party.colorIndex) }
        },
        trailingContent = { CallBackButton(call.kind.video, onCall) }
    )
}

@Composable
private fun CallBackButton(video: Boolean, onClick: () -> Unit) {
    FilledTonalIconButton(onClick = onClick, shape = MaterialTheme.shapes.medium) {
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
