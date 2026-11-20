package app.chirkut.ui.start

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import app.chirkut.community.SetupLink
import kotlinx.coroutines.launch

/** Joins the community of the typed or scanned link, then calls [onJoined]. */
@Composable
fun JoinLinkRoute(initialLink: String, onBack: () -> Unit, onJoined: () -> Unit) {
    ProfileFirst(onBack) { JoinWithLink(initialLink, onBack, onJoined) }
}

@Composable
private fun JoinWithLink(initialLink: String, onBack: () -> Unit, onJoined: () -> Unit) {
    val service = rememberCommunityService()
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(FormState()) }
    JoinLinkScreen(
        onBack = onBack,
        onJoin = { link ->
            scope.launch {
                state = FormState(busy = true)
                state = FormState(attempt { service.join(link) })
                if (state.problem == null) onJoined()
            }
        },
        form = JoinLinkForm(initialLink, state)
    )
}

/** Starts the community with the setup link of the server, then calls [onCreated]. */
@Composable
fun NameCommunityRoute(setup: SetupLink?, onBack: () -> Unit, onCreated: () -> Unit) {
    ProfileFirst(onBack) { NameCommunityForm(setup, onBack, onCreated) }
}

@Composable
private fun NameCommunityForm(setup: SetupLink?, onBack: () -> Unit, onCreated: () -> Unit) {
    val service = rememberCommunityService()
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(FormState()) }
    NameCommunityScreen(
        onBack = onBack,
        onCreate = { name ->
            scope.launch {
                state = FormState(busy = true)
                state = FormState(attempt { service.startCommunity(setup, name) })
                if (state.problem == null) onCreated()
            }
        },
        state = state
    )
}
