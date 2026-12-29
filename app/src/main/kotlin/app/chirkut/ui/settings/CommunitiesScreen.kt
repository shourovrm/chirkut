package app.chirkut.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.material3.ListItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.JoinedCommunity
import app.chirkut.ui.components.CommunityAvatar
import app.chirkut.ui.components.OpensMark
import app.chirkut.ui.components.PageRow
import app.chirkut.ui.components.RowDivider
import app.chirkut.ui.components.RowLabel
import app.chirkut.ui.components.RowName
import app.chirkut.ui.components.RowValue
import app.chirkut.ui.start.JOIN_LINK
import app.chirkut.ui.start.START_PLACE
import app.chirkut.ui.start.rememberCommunities
import app.chirkut.ui.start.rememberJoinedCommunities

/** The communities of this phone, and the two ways to get another one. */
@Composable
fun CommunitiesScreen(nav: SettingsNav) {
    val communities = rememberCommunities()
    val joined by rememberJoinedCommunities()
    SettingsPage(R.string.settings_communities, nav.back) {
        for (community in joined) {
            CommunityRow(community) {
                // The page of a community is that of the one that is shown.
                communities.show(community.service)
                nav.open(COMMUNITY_ROUTE)
            }
        }
        RowDivider()
        PageRow(
            RowLabel(R.string.action_join_community, R.drawable.ic_link),
            onClick = { nav.open(JOIN_LINK) }
        )
        PageRow(
            RowLabel(R.string.settings_start_community, R.drawable.ic_add),
            onClick = { nav.open(START_PLACE) }
        )
        // The code of a home with a community is on the page of that home.
        OwnerCodeRows { home -> joined.none { it.record.address().origin == home.origin } }
    }
}

@Composable
private fun CommunityRow(community: JoinedCommunity, onClick: () -> Unit) {
    val isWaiting = community.chats == null
    ListItem(
        headlineContent = { RowName(community.record.name) },
        leadingContent = { CommunityAvatar(community.record) },
        trailingContent = {
            if (isWaiting) RowValue(stringResource(R.string.waiting)) else OpensMark()
        },
        modifier = Modifier.clickable(enabled = !isWaiting, onClick = onClick)
    )
}
