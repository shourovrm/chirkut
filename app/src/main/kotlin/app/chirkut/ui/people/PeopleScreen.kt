package app.chirkut.ui.people

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.community.JoinedCommunity
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.components.IconBlock
import app.chirkut.ui.components.MemberAvatar
import app.chirkut.ui.components.RowName
import app.chirkut.ui.components.SectionHeader
import app.chirkut.ui.start.rememberCommunities
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

/**
 * The people of the [listed] communities. With more than one community each has a part of its
 * own under its name. Opening a row shows its community first, because the screens behind it
 * are about the shown one.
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
        for (part in rosters) {
            if (listed.size > 1) item { CommunityHeader(part.community.record.name) }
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
    val waiting = roster.waiting.size
    val (admins, others) = roster.members.partition { roster.isAdmin(it) }
    if (waiting > 0) item { WaitingRow(waiting) { onOpen { onOpenApprovals() } } }
    item { AnnouncementsRow { onOpen { onOpenAnnouncements() } } }
    item { SectionHeader(stringResource(R.string.section_admins)) }
    items(admins) { id -> CommunityMemberRow(part, id) { onOpen { onOpenMember(id) } } }
    item { SectionHeader(stringResource(R.string.section_members, others.size)) }
    items(others) { id -> CommunityMemberRow(part, id) { onOpen { onOpenMember(id) } } }
}

@Composable
private fun CommunityHeader(name: String) {
    Row(
        modifier = Modifier.padding(
            start = Spacing.dp16,
            top = Spacing.dp24,
            end = Spacing.dp16,
            bottom = Spacing.dp8
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        Avatar(name.take(1).uppercase(), colorIndex = 0, size = Sizes.communityAvatar)
        Text(
            text = name,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WaitingRow(count: Int, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(R.string.waiting_for_approval)) },
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { IconBlock(R.drawable.ic_how_to_reg) },
        trailingContent = {
            Badge(
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary
            ) {
                Text(count.toString())
            }
        }
    )
}

// Chats shows a community's last notice only, so the way to post the first one is here.
@Composable
private fun AnnouncementsRow(onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(R.string.announcements)) },
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { IconBlock(R.drawable.ic_campaign) }
    )
}

// An unconfirmed member is not backed by the admins' signed records; that matters more than
// who started the community.
@StringRes
private fun Roster.supportingLine(id: Int): Int? = when {
    !member(id).confirmed -> R.string.people_not_confirmed
    id == founder -> R.string.people_founder
    else -> null
}

/** The member [id] of the community of [part]. */
@Composable
internal fun CommunityMemberRow(part: CommunityRoster, id: Int, onClick: () -> Unit) {
    val member = part.roster.member(id)
    val line = part.roster.supportingLine(id)
    ListItem(
        headlineContent = { RowName(member.name) },
        modifier = Modifier.clickable(onClick = onClick),
        supportingContent = line?.let { { Text(stringResource(it)) } },
        leadingContent = {
            MemberAvatar(member, vault = part.community.chats?.vault)
        },
        trailingContent = {
            if (member.verified) {
                Icon(
                    painter = painterResource(R.drawable.ic_verified_user),
                    contentDescription = stringResource(R.string.verified),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    )
}
