package app.chirkut.ui.chats

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import app.chirkut.R
import app.chirkut.ui.components.RowName
import app.chirkut.ui.components.SectionHeader
import app.chirkut.ui.conversation.inputColors
import app.chirkut.ui.profile.PhotoAvatar
import app.chirkut.ui.profile.rememberOwnName
import app.chirkut.ui.profile.rememberOwnPhoto
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

/** Lists the people to start a chat with, under a search field and the other ways to start. */
@Composable
fun NewChatScreen(people: NewChatPeople, actions: NewChatActions) {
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
                if (!searching) {
                    item { Shortcuts(actions) }
                    item { SectionHeader(people.communityName) }
                    item { YouRow(actions.onMessageYourself) }
                }
                personRows(peopleMatching(people.members, query), actions)
                if (!searching && people.outsiders.isNotEmpty()) {
                    item { SectionHeader(stringResource(R.string.chats_other_communities)) }
                }
                personRows(peopleMatching(people.outsiders, query), actions)
            }
        }
    }
}

private fun LazyListScope.personRows(people: List<Person>, actions: NewChatActions) {
    items(people) { person -> MemberRow(person.member, onClick = { actions.onOpen(person) }) }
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
private fun Shortcuts(actions: NewChatActions) {
    val codes = actions.codes
    Row(Modifier.padding(horizontal = Spacing.dp8)) {
        Shortcut(R.drawable.ic_group_add, R.string.chats_new_group, actions.onNewGroup)
        Shortcut(R.drawable.ic_qr_code_scanner, R.string.people_scan_code, codes.onScan)
        Shortcut(R.drawable.ic_qr_code, R.string.contact_my_code, codes.onShowOwn)
        Shortcut(R.drawable.ic_link, R.string.guest_link, codes.onGuestLink)
    }
}

@Composable
private fun RowScope.Shortcut(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.dp4, vertical = Spacing.dp8),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.dp4)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun YouRow(onClick: () -> Unit) {
    val photo = rememberOwnPhoto()
    ListItem(
        headlineContent = { RowName(stringResource(R.string.chat_self)) },
        modifier = Modifier.clickable(onClick = onClick),
        supportingContent = { Text(stringResource(R.string.chats_notes_to_yourself)) },
        leadingContent = {
            PhotoAvatar(photo, rememberOwnName().take(1).uppercase(), Sizes.avatar)
        },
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
