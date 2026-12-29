package app.chirkut.ui.people

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import app.chirkut.community.CommunityException
import app.chirkut.community.CommunityService
import app.chirkut.community.InviteTerms
import app.chirkut.community.OpenInvite
import app.chirkut.community.Problem
import app.chirkut.community.Standing
import app.chirkut.storage.CommunityRecord
import app.chirkut.ui.start.rememberCommunityService
import kotlinx.coroutines.launch

/** What the Invite screen has to show. */
sealed interface InviteState {
    data object AdminsOnly : InviteState

    data object Making : InviteState

    class Failed(val problem: Problem) : InviteState

    class Ready(val communityName: String, val invite: OpenInvite) : InviteState
}

/** What the Invite screen shows now, and the action that replaces the link with a new one. */
class Inviting(val state: InviteState, val makeNew: (InviteTerms) -> Unit)

/** The invite link of the community that is shown: the one made before while it still works. */
@Composable
fun rememberInviting(): Inviting {
    val service = rememberCommunityService()
    val community by service.community.collectAsState()
    val current = community
    if (current == null || !current.mayInvite()) return Inviting(InviteState.AdminsOnly) {}
    return adminInviting(service, current.name)
}

// The phone of the founder learns that it is an admin with the first member list, seconds after
// the community started; the server lets it invite from the start.
internal fun CommunityRecord.mayInvite() = standingOf() == Standing.Admin || isFounder()

@Composable
private fun adminInviting(service: CommunityService, communityName: String): Inviting {
    val scope = rememberCoroutineScope()
    var state by remember(service) { mutableStateOf<InviteState>(InviteState.Making) }
    suspend fun show(invite: suspend () -> OpenInvite) {
        state = InviteState.Making
        state = try {
            InviteState.Ready(communityName, invite())
        } catch (failed: CommunityException) {
            InviteState.Failed(failed.problem)
        }
    }
    LaunchedEffect(service) { show { service.invites.current() } }
    return Inviting(state) { terms -> scope.launch { show { service.invites.makeNew(terms) } } }
}
