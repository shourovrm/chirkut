package app.chirkut.ui.people

import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.community.JoinedCommunity
import app.chirkut.community.Standing
import app.chirkut.storage.CommunityRecord
import app.chirkut.ui.components.CommunityAvatar
import app.chirkut.ui.components.CountBadge
import app.chirkut.ui.components.MemberAvatar
import app.chirkut.ui.components.OpensMark
import app.chirkut.ui.components.PageRow
import app.chirkut.ui.components.RowDivider
import app.chirkut.ui.components.RowLabel
import app.chirkut.ui.components.RowName
import app.chirkut.ui.components.RowValue
import app.chirkut.ui.profile.OwnAvatar
import app.chirkut.ui.profile.rememberOwnName
import app.chirkut.ui.start.rememberCommunities
import app.chirkut.ui.theme.Sizes

/**
 * The people of the [listed] communities, each under the row that opens the page of their
 * community. Opening a row shows its community first, because the screens behind it are about
 * the shown one.
 */
@Composable
fun PeopleScreen(
    listed: List<JoinedCommunity>,
    actions: PeopleActions,
    modifier: Modifier = Modifier
) {
    val communities = rememberCommunities()
    val rosters = rememberCommunityRosters(listed)
    LazyColumn(modifier) {
        rosters.forEachIndexed { index, part ->
            if (index > 0) item { RowDivider() }
            communityPart(part) { open ->
                communities.show(part.community.service)
                actions.open()
            }
        }
    }
}

private fun LazyListScope.communityPart(
    part: CommunityRoster,
    onOpen: (PeopleActions.() -> Unit) -> Unit
) {
    val roster = part.roster
    item { CommunityRow(part.community.record) { onOpen { onOpenCommunity() } } }
    item { OwnRow(part.community.record) { onOpen { onOpenProfile() } } }
    if (roster.waiting.isNotEmpty()) {
        item { WaitingRow(roster.waiting.size) { onOpen { onOpenApprovals() } } }
    }
    items(roster.members.sortedBy { roster.member(it).name.lowercase() }) { id ->
        CommunityMemberRow(part, id) { onOpen { onOpenPerson(roster.member(id).key) } }
    }
}

@Composable
private fun CommunityRow(community: CommunityRecord, onClick: () -> Unit) {
    ListItem(
        headlineContent = {
            Text(
                text = community.name,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { CommunityAvatar(community) },
        trailingContent = { OpensMark() }
    )
}

// This member, who is first in each community. A tap opens the own profile.
@Composable
private fun OwnRow(community: CommunityRecord, onClick: () -> Unit) {
    val isAdmin = community.standingOf() == Standing.Admin
    ListItem(
        headlineContent = { RowName(stringResource(R.string.people_me, rememberOwnName())) },
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { OwnAvatar(Sizes.avatar) },
        trailingContent = if (isAdmin) ({ RowValue(stringResource(R.string.admin)) }) else null
    )
}

/** The people who wait for an admin of the community. */
@Composable
fun WaitingRow(count: Int, onClick: () -> Unit) {
    PageRow(RowLabel(R.string.waiting, R.drawable.ic_how_to_reg), onClick) { CountBadge(count) }
}

/** The member [id] of the community of [part]. */
@Composable
internal fun CommunityMemberRow(part: CommunityRoster, id: Int, onClick: () -> Unit) {
    val member = part.roster.member(id)
    ListItem(
        headlineContent = { RowName(member.name) },
        modifier = Modifier.clickable(onClick = onClick),
        // Not backed by the admins' signed records, which is a warning and not a detail.
        supportingContent = if (member.confirmed) {
            null
        } else {
            { Text(stringResource(R.string.people_not_confirmed)) }
        },
        leadingContent = { MemberAvatar(member, vault = part.community.chats?.vault) },
        trailingContent = if (member.admin) ({ RowValue(stringResource(R.string.admin)) }) else null
    )
}
