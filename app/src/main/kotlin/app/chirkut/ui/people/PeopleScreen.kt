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
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.sample.Member
import app.chirkut.ui.components.IconBlock
import app.chirkut.ui.components.MemberAvatar
import app.chirkut.ui.theme.Spacing

@Composable
fun PeopleScreen(modifier: Modifier = Modifier, actions: PeopleActions = PeopleActions()) {
    val roster = rememberRoster()
    val waiting = roster.waiting.size
    val (admins, others) = roster.members.partition { roster.isAdmin(it) }
    LazyColumn(modifier) {
        if (waiting > 0) item { WaitingRow(waiting, actions.onOpenApprovals) }
        item { SectionHeader(stringResource(R.string.section_admins)) }
        items(admins) { id ->
            MemberRow(id, roster.member(id), id == roster.founder, actions.onOpenMember)
        }
        item { SectionHeader(stringResource(R.string.section_members, others.size)) }
        items(others) { id ->
            MemberRow(id, roster.member(id), id == roster.founder, actions.onOpenMember)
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

@Composable
private fun SectionHeader(title: String) {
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
private fun supportingLine(member: Member, isFounder: Boolean): Int? = when {
    !member.confirmed -> R.string.people_not_confirmed
    isFounder -> R.string.people_founder
    else -> null
}

@Composable
private fun MemberRow(id: Int, member: Member, isFounder: Boolean, onOpenMember: (Int) -> Unit) {
    ListItem(
        headlineContent = { Text(member.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = Modifier.clickable { onOpenMember(id) },
        supportingContent = supportingLine(member, isFounder)?.let { line ->
            { Text(stringResource(line)) }
        },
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
