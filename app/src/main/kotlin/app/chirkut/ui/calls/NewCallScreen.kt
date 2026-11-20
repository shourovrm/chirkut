package app.chirkut.ui.calls

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.call.CallCenter
import app.chirkut.call.CallPerson
import app.chirkut.ui.call.CallParty
import app.chirkut.ui.call.LocalCallCenter
import app.chirkut.ui.call.rememberCallPermissions
import app.chirkut.ui.call.toParty
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.people.BackTopBar
import app.chirkut.ui.people.CommunityRoster
import app.chirkut.ui.people.PeopleSample
import app.chirkut.ui.theme.Spacing

/**
 * The members of the community, each with a call and a video button. With a call center the
 * members are the real ones and a button starts the call; without one the sample members
 * stand in and the buttons give the member's id.
 */
@Composable
fun NewCallScreen(onBack: () -> Unit, onCall: (Int) -> Unit, onVideo: (Int) -> Unit) {
    val center = LocalCallCenter.current
    Scaffold(topBar = { BackTopBar(onBack, stringResource(R.string.action_new_call)) }) { padding ->
        if (center == null) {
            SampleMembers(padding, onCall, onVideo)
        } else {
            RealMembers(center, padding)
        }
    }
}

@Composable
private fun SampleMembers(padding: PaddingValues, onCall: (Int) -> Unit, onVideo: (Int) -> Unit) {
    LazyColumn(Modifier.padding(padding)) {
        items(CommunityRoster.members) { id ->
            val member = PeopleSample.everyone[id]
            val party = CallParty(member.name, member.initials, member.colorIndex)
            MemberCallRow(party, onCall = { onCall(id) }, onVideo = { onVideo(id) })
        }
    }
}

private class ChosenCall(val person: CallPerson, val video: Boolean)

@Composable
private fun RealMembers(center: CallCenter, padding: PaddingValues) {
    val people by produceState(initialValue = emptyList<CallPerson>(), center) {
        value = center.people()
    }
    val failed by center.couldNotStart.collectAsState()
    var chosen by remember { mutableStateOf<ChosenCall?>(null) }
    val askPermissions = rememberCallPermissions { granted ->
        chosen?.let { call ->
            if (granted.microphone) center.startCall(call.person.key, call.video && granted.camera)
        }
    }
    Column(Modifier.padding(padding)) {
        if (failed) {
            Text(
                text = stringResource(R.string.call_could_not_start),
                modifier = Modifier.padding(Spacing.dp16),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        LazyColumn {
            items(people, key = { it.key.toHexString() }) { person ->
                MemberCallRow(
                    party = person.toParty(),
                    onCall = {
                        chosen = ChosenCall(person, video = false)
                        askPermissions(false)
                    },
                    onVideo = {
                        chosen = ChosenCall(person, video = true)
                        askPermissions(true)
                    }
                )
            }
        }
    }
}

@Composable
private fun MemberCallRow(party: CallParty, onCall: () -> Unit, onVideo: () -> Unit) {
    ListItem(
        headlineContent = { Text(party.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingContent = { Avatar(party.initials, party.colorIndex) },
        trailingContent = {
            Row {
                IconButton(onClick = onCall) {
                    Icon(
                        painter = painterResource(R.drawable.ic_call),
                        contentDescription = stringResource(R.string.action_call)
                    )
                }
                IconButton(onClick = onVideo) {
                    Icon(
                        painter = painterResource(R.drawable.ic_videocam),
                        contentDescription = stringResource(R.string.action_video_call)
                    )
                }
            }
        }
    )
}
