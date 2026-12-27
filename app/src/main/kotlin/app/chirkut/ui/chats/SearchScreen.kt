package app.chirkut.ui.chats

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.components.SectionHeader
import app.chirkut.ui.conversation.InputField
import app.chirkut.ui.people.rememberRoster
import app.chirkut.ui.start.rememberCommunities
import app.chirkut.ui.start.rememberJoinedCommunities
import app.chirkut.ui.theme.Spacing

/** Finds chats of every community, and members of the shown one, by name. */
@Composable
fun SearchScreen(onBack: () -> Unit, onOpenChat: (String) -> Unit, onOpenMember: (Int) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Scaffold(topBar = { ChatsTopBar(R.string.action_search, onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .padding(Spacing.dp16)
                    .focusRequester(focus)
            ) {
                InputField(query, onChange = { query = it }, label = R.string.field_name)
            }
            SearchResults(query.trim(), onOpenChat, onOpenMember)
        }
    }
}

@Composable
private fun SearchResults(name: String, onOpenChat: (String) -> Unit, onOpenMember: (Int) -> Unit) {
    val communities = rememberCommunities()
    val joined by rememberJoinedCommunities()
    val usable = joined.filter { it.chats != null }
    val chats = rememberCommunityChats(usable).merged()
        .filter { it.item.summary.name.contains(name, ignoreCase = true) }
    val roster = rememberRoster()
    val members = roster.members.filter { roster.member(it).name.contains(name, ignoreCase = true) }
    if (chats.isEmpty() && members.isEmpty()) {
        NothingFound()
        return
    }
    LazyColumn {
        if (chats.isNotEmpty()) item { SectionHeader(stringResource(R.string.tab_chats)) }
        items(chats) { chat ->
            ChatRow(chat, several = usable.size > 1) {
                communities.show(chat.community.service)
                onOpenChat(chat.item.openId)
            }
        }
        if (members.isNotEmpty()) item { SectionHeader(stringResource(R.string.tab_people)) }
        items(members) { id ->
            MemberRow(roster.member(id), onClick = { onOpenMember(id) })
        }
    }
}

@Composable
private fun NothingFound() {
    Text(
        text = stringResource(R.string.search_nothing_found),
        modifier = Modifier.padding(Spacing.dp16),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
