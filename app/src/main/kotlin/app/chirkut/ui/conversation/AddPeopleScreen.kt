package app.chirkut.ui.conversation

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import app.chirkut.R
import app.chirkut.community.ServerException
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.addPeople
import app.chirkut.messaging.toHex
import app.chirkut.ui.chats.ChatsTopBar
import app.chirkut.ui.chats.MemberRow
import app.chirkut.ui.chats.Person
import app.chirkut.ui.chats.rememberPeople
import app.chirkut.ui.goBack
import app.chirkut.ui.theme.Spacing
import kotlinx.coroutines.launch

private const val TAG = "AddPeople"

/** Lists the members who are not in the chat yet and adds the ones that are ticked. */
@Composable
fun AddPeopleDestination(chatId: String, navController: NavHostController) {
    val service = ChatServices.current ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var adding by remember { mutableStateOf(false) }
    val inChat = produceState(emptyList<String>(), chatId) {
        value = service.storage.members.keys(chatId)
    }
    val candidates = rememberPeople(service).filter { person ->
        person.contact != null && person.contact.key.toHex() !in inChat.value
    }
    val add = { picked: List<Person> ->
        adding = true
        scope.launch {
            try {
                service.addPeople(chatId, picked.mapNotNull { it.contact })
                navController.popBackStack()
            } catch (e: ServerException) {
                failed(context, e)
            } catch (e: IllegalStateException) {
                failed(context, e)
            }
            adding = false
        }
        Unit
    }
    AddPeopleScreen(candidates, adding, AddPeopleActions({ navController.goBack() }, add))
}

// A person can retry both failures: the server did not answer, or a person has no key package
// left.
private fun failed(context: Context, cause: Exception) {
    Log.w(TAG, "people were not added", cause)
    Toast.makeText(context, R.string.conversation_add_people_failed, Toast.LENGTH_SHORT).show()
}

class AddPeopleActions(val onBack: () -> Unit, val onAdd: (List<Person>) -> Unit)

@Composable
fun AddPeopleScreen(people: List<Person>, adding: Boolean, actions: AddPeopleActions) {
    val picked = remember { emptyList<Person>().toMutableStateList() }
    val title = R.string.conversation_add_people
    Scaffold(topBar = { ChatsTopBar(title, actions.onBack) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(people) { person -> PickableMember(person, picked) }
            }
            Button(
                onClick = { actions.onAdd(picked.toList()) },
                enabled = picked.isNotEmpty() && !adding,
                modifier = Modifier.fillMaxWidth().padding(Spacing.dp16),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(stringResource(R.string.conversation_add))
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
