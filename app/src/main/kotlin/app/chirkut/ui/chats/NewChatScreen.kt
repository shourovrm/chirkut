package app.chirkut.ui.chats

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.components.PageRow
import app.chirkut.ui.components.RowDivider
import app.chirkut.ui.components.RowLabel
import app.chirkut.ui.components.RowName
import app.chirkut.ui.conversation.inputColors
import app.chirkut.ui.profile.OwnAvatar
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

/** Lists the people to start a chat with, under a search field and the other ways to start. */
@Composable
fun NewChatScreen(people: List<Person>, actions: NewChatActions) {
    var query by rememberSaveable { mutableStateOf("") }
    val searching = query.isNotBlank()
    Scaffold(topBar = { ChatsTopBar(R.string.action_new_chat, actions.onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            SearchField(query, onChange = { query = it })
            LazyColumn {
                if (!searching) item { OtherRows(actions) }
                items(peopleMatching(people, query)) { person ->
                    MemberRow(person.member, onClick = { actions.onOpen(person) })
                }
            }
        }
    }
}

private fun peopleMatching(people: List<Person>, query: String): List<Person> =
    people.filter { it.member.name.contains(query.trim(), ignoreCase = true) }

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.dp16, vertical = Spacing.dp8),
        placeholder = { Text(stringResource(R.string.action_search)) },
        leadingIcon = {
            Icon(painter = painterResource(R.drawable.ic_search), contentDescription = null)
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors = inputColors()
    )
}

@Composable
private fun OtherRows(actions: NewChatActions) {
    val ways = actions.ways
    PageRow(RowLabel(R.string.chats_new_group, R.drawable.ic_group_add), ways.onNewGroup)
    PageRow(RowLabel(R.string.people_scan_code, R.drawable.ic_qr_code_scanner), ways.onScan)
    PageRow(RowLabel(R.string.guest_link, R.drawable.ic_link), ways.onGuestLink)
    RowDivider()
    ListItem(
        headlineContent = { RowName(stringResource(R.string.chats_notes_to_yourself)) },
        modifier = Modifier.clickable(onClick = actions.onOpenNotes),
        leadingContent = { OwnAvatar(Sizes.avatar) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatsTopBar(@StringRes title: Int, onBack: () -> Unit) {
    TopAppBar(
        title = { Text(stringResource(title)) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.action_back)
                )
            }
        }
    )
}
