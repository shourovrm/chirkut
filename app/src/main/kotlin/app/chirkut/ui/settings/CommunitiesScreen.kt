package app.chirkut.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.community.Standing
import app.chirkut.storage.CommunityRecord
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.start.rememberCommunity
import app.chirkut.ui.start.rememberMembers

@Composable
fun CommunitiesScreen(nav: SettingsNav, actions: CommunityActions) {
    val community by rememberCommunity()
    val members by rememberMembers()
    SettingsPage(R.string.settings_communities, nav.back) {
        community?.let { joined ->
            val memberCount = members.count { it.roleOf() != Standing.Waiting }
            CommunityRow(joined, memberCount) { nav.open(communitySettingsRoute(joined.name)) }
        }
        SectionHeader(R.string.settings_section_add)
        ValueRow(R.string.action_join_community, value = null, onClick = actions.onJoin)
        ValueRow(R.string.settings_start_community, value = null, onClick = actions.onStart)
    }
}

@Composable
private fun CommunityRow(community: CommunityRecord, memberCount: Int, onClick: () -> Unit) {
    ListItem(
        headlineContent = {
            Text(community.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        supportingContent = { Text(stringResource(R.string.section_members, memberCount)) },
        leadingContent = { Avatar(community.name.take(1).uppercase(), colorIndex = 0) },
        modifier = Modifier.clickable(onClick = onClick)
    )
}
