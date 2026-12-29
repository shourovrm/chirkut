package app.chirkut.ui.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import app.chirkut.R
import app.chirkut.community.CommunityException
import app.chirkut.community.ContactCode
import app.chirkut.community.Problem
import app.chirkut.community.startChatWith
import app.chirkut.messaging.toHex
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.conversation.colorIndexOf
import app.chirkut.ui.start.ProblemLine
import app.chirkut.ui.start.rememberCommunities
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing
import kotlinx.coroutines.launch

/**
 * The person of a scanned or opened contact code. The chat starts only after a tap, because
 * any web page can open this screen.
 */
@Composable
fun AddContactScreen(link: String, onBack: () -> Unit, onOpenChat: (chatId: String) -> Unit) {
    Scaffold(topBar = { BackTopBar(onBack, stringResource(R.string.contact_add)) }) { padding ->
        val modifier = Modifier.padding(padding).fillMaxSize().padding(Spacing.dp16)
        if (ContactCode.isContactCode(link)) {
            NewContact(remember(link) { ContactCode.parse(link) }, onOpenChat, modifier)
        } else {
            Column(modifier) { ProblemLine(Problem.BadLink) }
        }
    }
}

@Composable
private fun NewContact(code: ContactCode, onOpenChat: (String) -> Unit, modifier: Modifier) {
    val communities = rememberCommunities()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<Problem?>(null) }
    val start: () -> Unit = {
        scope.launch {
            busy = true
            problem = null
            try {
                onOpenChat(communities.startChatWith(code))
            } catch (refused: CommunityException) {
                problem = refused.problem
            }
            busy = false
        }
    }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.dp16)
    ) {
        Avatar(
            code.name.take(1).uppercase(),
            colorIndexOf(code.key.toHex()),
            size = Sizes.largeAvatar
        )
        Text(
            text = code.name,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        problem?.let { ProblemLine(it) }
        Button(onClick = start, enabled = !busy, shape = MaterialTheme.shapes.medium) {
            Text(stringResource(R.string.people_message))
        }
    }
}
