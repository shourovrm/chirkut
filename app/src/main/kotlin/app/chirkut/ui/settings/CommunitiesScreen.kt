package app.chirkut.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.community.JoinedCommunity
import app.chirkut.community.Standing
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.components.SectionHeader
import app.chirkut.ui.start.rememberCommunities
import app.chirkut.ui.start.rememberJoinedCommunities
import app.chirkut.ui.start.rememberMembers

@Composable
fun CommunitiesScreen(nav: SettingsNav, actions: CommunityActions) {
    val communities = rememberCommunities()
    val joined by rememberJoinedCommunities()
    SettingsPage(R.string.settings_communities, nav.back) {
        for (community in joined) {
            key(community.record.id) {
                CommunityRow(community) {
                    // The settings of a community are those of the one that is shown.
                    communities.show(community.service)
                    nav.open(communitySettingsRoute(community.record.name))
                }
            }
        }
        OwnerCodeRows()
        SectionHeader(stringResource(R.string.settings_section_add))
        ValueRow(R.string.action_join_community, value = null, onClick = actions.onJoin)
        ValueRow(R.string.settings_start_community, value = null, onClick = actions.onStart)
    }
}

@Composable
private fun CommunityRow(community: JoinedCommunity, onClick: () -> Unit) {
    val members by rememberMembers(community.service)
    val memberCount = members.count { it.roleOf() != Standing.Waiting }
    val name = community.record.name
    val waiting = community.chats == null
    val status = if (waiting) {
        stringResource(R.string.waiting_for_approval)
    } else {
        stringResource(R.string.section_members, memberCount)
    }
    ListItem(
        headlineContent = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = { Text(status) },
        leadingContent = { Avatar(name.take(1).uppercase(), colorIndex = 0) },
        modifier = Modifier.clickable(enabled = !waiting, onClick = onClick)
    )
}
