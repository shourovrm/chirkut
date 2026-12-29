package app.chirkut.ui.people

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import app.chirkut.community.JoinedCommunity

/** A community and who is in it. */
class CommunityRoster(val community: JoinedCommunity, val roster: Roster)

/** The rosters of [communities], in the same order. */
@Composable
fun rememberCommunityRosters(communities: List<JoinedCommunity>): List<CommunityRoster> {
    val rosters = mutableListOf<CommunityRoster>()
    for (community in communities) {
        key(community.record.id) {
            rosters += CommunityRoster(community, rememberRoster(community.service))
        }
    }
    return rosters
}
