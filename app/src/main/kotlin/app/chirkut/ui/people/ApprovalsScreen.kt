package app.chirkut.ui.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.sample.Member
import app.chirkut.ui.components.MemberAvatar
import app.chirkut.ui.components.RowName
import app.chirkut.ui.theme.Spacing

@Composable
fun ApprovalsScreen(onBack: () -> Unit) {
    val roster = rememberRoster()
    val waiting = roster.waiting
    Scaffold(
        topBar = { BackTopBar(onBack, stringResource(R.string.waiting)) }
    ) { padding ->
        if (waiting.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.people_nobody_waiting),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }
        LazyColumn(Modifier.padding(padding)) {
            items(waiting) { id ->
                ApprovalRow(
                    roster.member(id),
                    onApprove = { roster.approve(id) },
                    onDecline = { roster.decline(id) }
                )
            }
        }
    }
}

@Composable
private fun ApprovalRow(member: Member, onApprove: () -> Unit, onDecline: () -> Unit) {
    ListItem(
        headlineContent = { RowName(member.name) },
        leadingContent = { MemberAvatar(member) },
        trailingContent = {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.dp4)) {
                IconButton(onClick = onDecline) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.people_decline)
                    )
                }
                FilledTonalButton(onClick = onApprove, shape = MaterialTheme.shapes.medium) {
                    Text(stringResource(R.string.people_approve))
                }
            }
        }
    )
}
