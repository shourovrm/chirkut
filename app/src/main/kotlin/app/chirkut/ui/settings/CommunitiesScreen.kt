package app.chirkut.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.ui.components.Avatar

@Composable
fun CommunitiesScreen(nav: SettingsNav, actions: CommunityActions) {
    SettingsPage(R.string.settings_communities, nav.back) {
        for (community in SettingsSample.communities) {
            ListItem(
                headlineContent = {
                    Text(community.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                supportingContent = {
                    Text(stringResource(R.string.section_members, community.members))
                },
                leadingContent = { Avatar(community.initials, community.colorIndex) },
                modifier = Modifier.clickable {
                    nav.open(communitySettingsRoute(community.name))
                }
            )
        }
        SectionHeader(R.string.settings_section_add)
        ValueRow(R.string.action_join_community, value = null, onClick = actions.onJoin)
        ValueRow(R.string.settings_start_community, value = null, onClick = actions.onStart)
    }
}
