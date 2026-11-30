package app.chirkut.ui.people

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import app.chirkut.community.CommunityException
import app.chirkut.community.CommunityService
import app.chirkut.community.InviteLifetime
import app.chirkut.community.Problem
import app.chirkut.community.Standing
import app.chirkut.sample.SampleData
import app.chirkut.ui.start.rememberCommunityService

/** What the Invite screen has to show. */
sealed interface InviteState {
    data object AdminsOnly : InviteState

    data object Making : InviteState

    class Failed(val problem: Problem) : InviteState

    class Ready(val communityName: String, val link: String, val lifetime: InviteLifetime) :
        InviteState
}

/**
 * A new invite link that works for [lifetime] when this phone is the admin of a real
 * community, otherwise the sample link. Opening the screen, or choosing another lifetime,
 * makes a new link, and the one made before stops working.
 */
@Composable
fun rememberInvite(lifetime: InviteLifetime): InviteState {
    val service = rememberCommunityService()
    val community by service.community.collectAsState()
    val current = community
    return when {
        current == null ->
            InviteState.Ready(SampleData.COMMUNITY_NAME, PeopleSample.INVITE_LINK, lifetime)
        current.standingOf() != Standing.Admin -> InviteState.AdminsOnly
        else -> madeInvite(service, current.name, lifetime)
    }
}

@Composable
private fun madeInvite(
    service: CommunityService,
    communityName: String,
    lifetime: InviteLifetime
): InviteState {
    // A new choice restarts this block and cancels the request of the old one, so a slow
    // earlier answer cannot replace the later choice.
    val invite by produceState<InviteState>(InviteState.Making, service, lifetime) {
        // The value of the old choice stays until this one is set; the old link must not show.
        value = InviteState.Making
        value = try {
            InviteState.Ready(communityName, service.inviteLink(lifetime), lifetime)
        } catch (failed: CommunityException) {
            InviteState.Failed(failed.problem)
        }
    }
    // The block starts after the first frame of a new choice, which still holds the old link.
    val made = invite
    if (made is InviteState.Ready && made.lifetime != lifetime) return InviteState.Making
    return made
}
