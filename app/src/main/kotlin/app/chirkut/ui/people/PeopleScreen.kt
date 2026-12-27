package app.chirkut.ui.people

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.sample.Member
import app.chirkut.ui.components.IconBlock
import app.chirkut.ui.components.MemberAvatar
import app.chirkut.ui.components.RowName
import app.chirkut.ui.theme.Spacing

@Composable
fun PeopleScreen(modifier: Modifier = Modifier, actions: PeopleActions = PeopleActions()) {
    val roster = rememberRoster()
    val waiting = roster.waiting.size
    val (admins, others) = roster.members.partition { roster.isAdmin(it) }
    LazyColumn(modifier) {
        if (waiting > 0) item { WaitingRow(waiting, actions.onOpenApprovals) }
        item { AnnouncementsRow(actions.onOpenAnnouncements) }
        item { SectionHeader(stringResource(R.string.section_admins)) }
        items(admins) { id ->
            MemberRow(roster.member(id), roster.supportingLine(id)) { actions.onOpenMember(id) }
        }
        item { SectionHeader(stringResource(R.string.section_members, others.size)) }
        items(others) { id ->
            MemberRow(roster.member(id), roster.supportingLine(id)) { actions.onOpenMember(id) }
        }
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

@Composable
internal fun SectionHeader(title: String) {
    Text(
        text = title,
        modifier = Modifier.padding(horizontal = Spacing.dp16, vertical = Spacing.dp8),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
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

@Composable
private fun MemberRow(member: Member, @StringRes line: Int?, onClick: () -> Unit) {
    ListItem(
        headlineContent = { RowName(member.name) },
        modifier = Modifier.clickable(onClick = onClick),
        supportingContent = line?.let { { Text(stringResource(it)) } },
        leadingContent = { MemberAvatar(member) },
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
