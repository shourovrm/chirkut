package app.chirkut.ui.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.CommunityException
import app.chirkut.community.GuestLink
import app.chirkut.community.Problem
import app.chirkut.ui.start.ProblemLine
import app.chirkut.ui.start.rememberCommunities
import app.chirkut.ui.theme.Spacing
import kotlinx.coroutines.launch

/**
 * The page a guest link opens: the member who invited them and a name to chat under. The chat
 * starts only after a tap, because any web page can open this screen.
 */
@Composable
fun GuestJoinScreen(link: String, onBack: () -> Unit, onOpenChat: (chatId: String) -> Unit) {
    Scaffold(topBar = { BackTopBar(onBack, stringResource(R.string.guest_title)) }) { padding ->
        val modifier = Modifier.padding(padding).fillMaxSize().padding(Spacing.dp16)
        if (GuestLink.isGuestLink(link)) {
            GuestForm(remember(link) { GuestLink.parse(link) }, onOpenChat, modifier)
        } else {
            Column(modifier) { ProblemLine(Problem.BadLink) }
        }
    }
}

@Composable
private fun GuestForm(link: GuestLink, onOpenChat: (String) -> Unit, modifier: Modifier) {
    val communities = rememberCommunities()
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<Problem?>(null) }
    val start: () -> Unit = {
        scope.launch {
            busy = true
            problem = null
            try {
                onOpenChat(communities.joinAsGuest(link, name.trim()))
            } catch (refused: CommunityException) {
                problem = refused.problem
            }
            busy = false
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.dp16)) {
        Text(
            text = stringResource(R.string.guest_join_body, link.member.name),
            style = MaterialTheme.typography.bodyLarge
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.guest_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        problem?.let { ProblemLine(it) }
        Button(
            onClick = start,
            enabled = !busy && name.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium
        ) { Text(stringResource(R.string.guest_start)) }
    }
}
