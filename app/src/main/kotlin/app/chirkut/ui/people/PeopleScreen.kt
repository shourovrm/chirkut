package app.chirkut.ui.people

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
import app.chirkut.sample.SampleData
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.components.IconBlock
import app.chirkut.ui.theme.Spacing

/** Where a row of the People tab leads. onOpenMember gets the member's id. */
data class PeopleActions(
    val onOpenMember: (Int) -> Unit = {},
    val onOpenApprovals: () -> Unit = {}
)

@Composable
fun PeopleScreen(modifier: Modifier = Modifier, actions: PeopleActions = PeopleActions()) {
    val admins = SampleData.members.filter { it.admin }
    val others = SampleData.members.filterNot { it.admin }
    val open = { member: Member -> actions.onOpenMember(PeopleSample.memberId(member)) }
    LazyColumn(modifier) {
        item { WaitingRow(SampleData.WAITING_FOR_APPROVAL, actions.onOpenApprovals) }
        item { SectionHeader(stringResource(R.string.section_admins)) }
        items(admins) { member -> MemberRow(member, onClick = { open(member) }) }
        item { SectionHeader(stringResource(R.string.section_members, others.size)) }
        items(others) { member -> MemberRow(member, onClick = { open(member) }) }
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

@Composable
private fun MemberRow(member: Member, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(member.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { Avatar(member.initials, member.colorIndex) },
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
