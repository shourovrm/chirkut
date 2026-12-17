package app.chirkut.ui.share

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.messaging.ChatService
import app.chirkut.messaging.ChatServices
import app.chirkut.ui.chats.ChatAvatar
import app.chirkut.ui.chats.MemberRow
import app.chirkut.ui.chats.merged
import app.chirkut.ui.chats.rememberCommunityChats
import app.chirkut.ui.chats.rememberPeople
import app.chirkut.ui.people.BackTopBar
import app.chirkut.ui.start.rememberCommunities
import app.chirkut.ui.start.rememberJoinedCommunities
import app.chirkut.ui.theme.Spacing

/**
 * Share to: the chats, then the people of the shown community. What another app shares can go
 * to a chat of any community; a forwarded message stays in its own.
 */
@Composable
fun ShareScreen(actions: ShareActions) {
    val service = ChatServices.current
    Scaffold(topBar = {
        val forwarding = PendingShare.item is SharedItem.Forward
        val title = if (forwarding) R.string.forward_title else R.string.share_title
        BackTopBar(actions.onBack, stringResource(title))
    }) { padding ->
        if (service == null) {
            Text(
                text = stringResource(R.string.empty_home_title),
                modifier = Modifier.padding(padding).padding(Spacing.dp16)
            )
        } else {
            ShareList(service, actions, Modifier.padding(padding))
        }
    }
}

@Composable
private fun ShareList(service: ChatService, actions: ShareActions, modifier: Modifier) {
    val communities = rememberCommunities()
    val joined by rememberJoinedCommunities()
    val usable = joined.filter { it.chats != null }
    val offered = if (PendingShare.item is SharedItem.Forward) {
        usable.filter { it.chats === service }
    } else {
        usable
    }
    val chats = rememberCommunityChats(offered).merged()
    val people = rememberPeople(service)
    LazyColumn(modifier.fillMaxSize()) {
        item { SectionTitle(R.string.tab_chats) }
        items(chats) { chat ->
            val summary = chat.item.summary
            val communityName = chat.community.record.name
            ListItem(
                overlineContent = if (offered.size > 1) ({ Text(communityName) }) else null,
                headlineContent = {
                    Text(summary.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                leadingContent = { ChatAvatar(summary, chat.item.openId, chat.community.service) },
                modifier = Modifier.clickable {
                    communities.show(chat.community.service)
                    actions.onChat(chat.item.openId)
                }
            )
        }
        item { SectionTitle(R.string.tab_people) }
        items(people) { person ->
            MemberRow(person.member, onClick = { actions.onPerson(person) })
        }
    }
}

@Composable
private fun SectionTitle(label: Int) {
    Text(
        text = stringResource(label),
        modifier = Modifier.padding(horizontal = Spacing.dp16, vertical = Spacing.dp8),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
}
