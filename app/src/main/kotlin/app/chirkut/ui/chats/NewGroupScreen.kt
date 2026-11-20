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
import app.chirkut.sample.Member
import app.chirkut.sample.SampleData
import app.chirkut.ui.conversation.InputField
import app.chirkut.ui.theme.Spacing

/** Tick the members, name the group and create it. */
@Composable
fun NewGroupScreen(onBack: () -> Unit, onCreate: (String, List<Member>) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    val picked = remember { emptyList<Member>().toMutableStateList() }
    Scaffold(topBar = { ChatsTopBar(R.string.chats_new_group, onBack) }) { padding ->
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
                items(SampleData.members) { member -> PickableMember(member, picked) }
            }
            Button(
                onClick = { onCreate(name.trim(), picked.toList()) },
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
private fun PickableMember(member: Member, picked: SnapshotStateList<Member>) {
    val toggle = { if (member in picked) picked.remove(member) else picked.add(member) }
    MemberRow(
        member = member,
        onClick = { toggle() },
        trailing = { Checkbox(checked = member in picked, onCheckedChange = { toggle() }) }
    )
}
