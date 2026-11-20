package app.chirkut.ui.calls

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.people.BackTopBar
import app.chirkut.ui.people.CommunityRoster
import app.chirkut.ui.people.PeopleSample

/** The members of the community, each with a call and a video button. Both get the member's id. */
@Composable
fun NewCallScreen(onBack: () -> Unit, onCall: (Int) -> Unit, onVideo: (Int) -> Unit) {
    Scaffold(topBar = { BackTopBar(onBack, stringResource(R.string.action_new_call)) }) { padding ->
        LazyColumn(Modifier.padding(padding)) {
            items(CommunityRoster.members) { id ->
                MemberCallRow(id, onCall = { onCall(id) }, onVideo = { onVideo(id) })
            }
        }
    }
}

@Composable
private fun MemberCallRow(id: Int, onCall: () -> Unit, onVideo: () -> Unit) {
    val member = PeopleSample.everyone[id]
    ListItem(
        headlineContent = { Text(member.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingContent = { Avatar(member.initials, member.colorIndex) },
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
