package app.chirkut.ui.start

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import app.chirkut.community.SetupLink
import kotlinx.coroutines.launch

/** Joins the community of [link], which is empty when the person has yet to paste or scan one. */
@Composable
fun JoinLinkRoute(link: String, actions: JoinActions) {
    ProfileFirst { JoinWithLink(link, actions) }
}

@Composable
private fun JoinWithLink(link: String, actions: JoinActions) {
    val communities = rememberCommunities()
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(FormState()) }
    val form = JoinForm(state) { chosen ->
        scope.launch {
            state = FormState(busy = true)
            state = FormState(attempt { communities.join(chosen) })
            if (state.problem == null) actions.onJoined()
        }
    }
    if (link.isEmpty()) {
        JoinLinkScreen(form, actions.onScan, actions.onBack)
    } else {
        ConfirmJoinScreen(link, form, actions.onBack)
    }
}

/** Starts the community with the setup link of the server, then calls [onCreated]. */
@Composable
fun NameCommunityRoute(setup: SetupLink?, onBack: () -> Unit, onCreated: () -> Unit) {
    ProfileFirst { NameCommunityForm(setup, onBack, onCreated) }
}

@Composable
private fun NameCommunityForm(setup: SetupLink?, onBack: () -> Unit, onCreated: () -> Unit) {
    val communities = rememberCommunities()
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(FormState()) }
    NameCommunityScreen(
        onBack = onBack,
        onCreate = { name ->
            scope.launch {
                state = FormState(busy = true)
                state = FormState(attempt { communities.start(setup, name) })
                if (state.problem == null) onCreated()
            }
        },
        state = state
    )
}
