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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.messaging.ChatService
import app.chirkut.messaging.ChatServices
import app.chirkut.ui.chats.ChatAvatar
import app.chirkut.ui.chats.MemberRow
import app.chirkut.ui.chats.rememberChatListContent
import app.chirkut.ui.chats.rememberPeople
import app.chirkut.ui.people.BackTopBar
import app.chirkut.ui.theme.Spacing

/** Share to: the chats, then the people of the community. */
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
    val chats = rememberChatListContent(service).chats
    val people = rememberPeople(service)
    LazyColumn(modifier.fillMaxSize()) {
        item { SectionTitle(R.string.tab_chats) }
        items(chats) { chat ->
            ListItem(
                headlineContent = {
                    Text(chat.summary.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                leadingContent = { ChatAvatar(chat.summary, chat.openId) },
                modifier = Modifier.clickable { actions.onChat(chat.openId) }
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
