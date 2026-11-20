package app.chirkut.ui.chats

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.conversation.InputField
import app.chirkut.ui.theme.Spacing

class NewGroupActions(val onBack: () -> Unit, val onCreate: (String, List<Person>) -> Unit)

/** Tick the members, name the group and create it. */
@Composable
fun NewGroupScreen(people: List<Person>, actions: NewGroupActions) {
    var name by rememberSaveable { mutableStateOf("") }
    val picked = remember { emptyList<Person>().toMutableStateList() }
    Scaffold(topBar = { ChatsTopBar(R.string.chats_new_group, actions.onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
        ) {
            Column(modifier = Modifier.padding(Spacing.dp16)) {
                InputField(name, onChange = { name = it }, label = R.string.chats_group_name)
            }
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(people) { person -> PickableMember(person, picked) }
            }
            Button(
                onClick = { actions.onCreate(name.trim(), picked.toList()) },
                enabled = name.isNotBlank() && picked.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.dp16),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(stringResource(R.string.chats_create_group))
            }
        }
    }
}

@Composable
private fun PickableMember(person: Person, picked: SnapshotStateList<Person>) {
    val toggle = { if (person in picked) picked.remove(person) else picked.add(person) }
    MemberRow(
        member = person.member,
        onClick = { toggle() },
        trailing = { Checkbox(checked = person in picked, onCheckedChange = { toggle() }) }
    )
}
