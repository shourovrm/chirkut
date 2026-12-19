package app.chirkut.ui.chats

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.components.IconBlock
import app.chirkut.ui.conversation.InputField
import app.chirkut.ui.theme.Spacing

/** Lists the people to start a chat with. New group and the contact codes come first. */
@Composable
fun NewChatScreen(people: List<Person>, actions: NewChatActions) {
    var query by rememberSaveable { mutableStateOf("") }
    Scaffold(topBar = { ChatsTopBar(R.string.action_new_chat, actions.onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(modifier = Modifier.padding(Spacing.dp16)) {
                InputField(query, onChange = { query = it }, label = R.string.action_search)
            }
            LazyColumn {
                if (query.isBlank()) item { ActionRows(actions) }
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
private fun ActionRows(actions: NewChatActions) {
    Column {
        ActionRow(R.string.chats_new_group, R.drawable.ic_group, actions.onNewGroup)
        ActionRow(R.string.chats_message_yourself, R.drawable.ic_person, actions.onMessageYourself)
        ActionRow(R.string.people_scan_code, R.drawable.ic_qr_code_scanner, actions.codes.onScan)
        ActionRow(R.string.contact_my_code, R.drawable.ic_qr_code, actions.codes.onShowOwn)
        ActionRow(R.string.guest_link, R.drawable.ic_person_add, actions.codes.onGuestLink)
    }
}

@Composable
private fun ActionRow(@StringRes label: Int, @DrawableRes icon: Int, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(label)) },
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { IconBlock(icon) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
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
