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

    class Ready(val communityName: String, val link: String) : InviteState
}

/**
 * A new invite link when this phone is the admin of a real community, otherwise the sample
 * link. Opening the screen makes a new link, and the one made before stops working.
 */
@Composable
fun rememberInvite(): InviteState {
    val service = rememberCommunityService()
    val community by service.community.collectAsState()
    val current = community
    return when {
        current == null -> InviteState.Ready(SampleData.COMMUNITY_NAME, PeopleSample.INVITE_LINK)
        current.standingOf() != Standing.Admin -> InviteState.AdminsOnly
        else -> madeInvite(service, current.name)
    }
}

@Composable
private fun madeInvite(service: CommunityService, communityName: String): InviteState {
    val invite by produceState<InviteState>(InviteState.Making, service) {
        value = try {
            InviteState.Ready(communityName, service.inviteLink(InviteLifetime.Day))
        } catch (failed: CommunityException) {
            InviteState.Failed(failed.problem)
        }
    }
    return invite
}
