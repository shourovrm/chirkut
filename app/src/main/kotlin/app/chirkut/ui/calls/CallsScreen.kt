package app.chirkut.ui.calls

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.call.CallPerson
import app.chirkut.community.JoinedCommunity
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
import app.chirkut.ui.start.rememberCommunities
import app.chirkut.ui.theme.Sizes

/** Calls that share a row and the community they were in. */
private class CommunityCalls(val community: JoinedCommunity, val group: CallGroup)

/**
 * The Calls tab: the calls in the [listed] communities, by day. Repeated calls share a row, and
 * with more than one community each row names its own. A tap on a row opens the call info of
 * that person; the button at its end calls them back.
 */
@Composable
fun CallsScreen(
    listed: List<JoinedCommunity>,
    onOpenCall: (memberKey: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val center = LocalCallCenter.current ?: return
    val communities = rememberCommunities()
    var chosen by remember { mutableStateOf<CallHistoryEntry?>(null) }
    val askPermissions = rememberCallPermissions { granted ->
        chosen?.let { entry ->
            val video = entry.kind.video && granted.camera
            val memberKey = entry.who.memberKey.hexToByteArray()
            if (granted.microphone) center.startCall(listOf(memberKey), video)
        }
    }
    val days = rememberCalls(listed).groupBy { dayOf(it.group.latest.timing.startedAtMillis) }
    LazyColumn(modifier) {
        for ((day, rows) in days) {
            item(key = day.toString()) { SectionHeader(dayLabel(day)) }
            items(rows, key = { it.community.record.id + it.group.latest.id }) { row ->
                val call = row.group.latest
                CallRow(
                    row.group,
                    communityName = if (listed.size > 1) row.community.record.name else null,
                    CallRowActions(
                        onOpen = {
                            communities.show(row.community.service)
                            onOpenCall(call.who.memberKey)
                        },
                        // A call starts in the community that is shown.
                        onCall = {
                            communities.show(row.community.service)
                            chosen = call
                            askPermissions(call.kind.video)
                        }
                    )
                )
            }
        }
    }
}

/** The calls of all the [communities] as one list, the latest first. */
@Composable
private fun rememberCalls(communities: List<JoinedCommunity>): List<CommunityCalls> {
    val calls = mutableListOf<CommunityCalls>()
    for (community in communities) {
        key(community.record.id) {
            val history = community.service.database.callHistory()
            val entries by remember(history) { history.observeAll() }
                .collectAsState(initial = emptyList())
            calls += groupCalls(entries).map { CommunityCalls(community, it) }
        }
    }
    return calls.sortedByDescending { it.group.latest.timing.startedAtMillis }
}

private class CallRowActions(val onOpen: () -> Unit, val onCall: () -> Unit)

@Composable
private fun CallRow(group: CallGroup, communityName: String?, actions: CallRowActions) {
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
        modifier = Modifier.clickable(onClick = actions.onOpen),
        overlineContent = communityName?.let {
            { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        },
        headlineContent = { RowName(name) },
        supportingContent = { CallLine(call.direction(), line) },
        leadingContent = {
            PersonAvatar(party.memberKey, Sizes.avatar) { Avatar(party.initials, party.colorIndex) }
        },
        trailingContent = { CallBackButton(call.kind.video, actions.onCall) }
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
