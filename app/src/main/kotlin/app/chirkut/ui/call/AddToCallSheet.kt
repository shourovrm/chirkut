package app.chirkut.ui.call

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.call.CallPerson
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.components.PersonAvatar
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

// How faint a member who is in the call already shows: Material's disabled content.
private const val IN_CALL_ALPHA = 0.38f

/**
 * The members who can be called into the running call, with a search. Those in it already,
 * by the hex keys in [inCall], are greyed out. [room] is how many more people fit. Tapping a
 * member calls them and closes the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToCallSheet(inCall: List<String>, room: Int, onDismiss: () -> Unit) {
    val center = LocalCallCenter.current ?: return
    val people by produceState(initialValue = emptyList<CallPerson>(), center) {
        value = center.people()
    }
    var search by rememberSaveable { mutableStateOf("") }
    val shown = people.filter { it.name.contains(search.trim(), ignoreCase = true) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = stringResource(R.string.call_add_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = Spacing.dp16)
        )
        SearchField(search) { search = it }
        LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
            items(shown, key = { it.key.toHexString() }) { person ->
                val already = person.key.toHexString() in inCall
                MemberRow(person.toParty(), already) {
                    center.addToCall(person.key)
                    onDismiss()
                }
            }
        }
        Text(
            text = pluralStringResource(R.plurals.call_add_room, room, room),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(Spacing.dp16)
        )
    }
}

@Composable
private fun SearchField(search: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = search,
        onValueChange = onChange,
        placeholder = { Text(stringResource(R.string.call_add_search)) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().padding(Spacing.dp16)
    )
}

@Composable
private fun MemberRow(party: CallParty, inCall: Boolean, onAdd: () -> Unit) {
    ListItem(
        headlineContent = { Text(party.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingContent = {
            PersonAvatar(party.memberKey, Sizes.avatar) { Avatar(party.initials, party.colorIndex) }
        },
        trailingContent = {
            if (inCall) Text(stringResource(R.string.call_add_in_call))
        },
        modifier = Modifier
            .alpha(if (inCall) IN_CALL_ALPHA else 1f)
            .clickable(enabled = !inCall, onClick = onAdd)
    )
}
