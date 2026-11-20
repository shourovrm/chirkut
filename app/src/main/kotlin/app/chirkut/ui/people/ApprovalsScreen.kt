package app.chirkut.ui.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.sample.Member
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.theme.Spacing

@Composable
fun ApprovalsScreen(onBack: () -> Unit) {
    val waiting = remember { PeopleSample.waiting.toMutableStateList() }
    Scaffold(
        topBar = { BackTopBar(onBack, stringResource(R.string.waiting_for_approval)) }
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
            items(waiting) { member ->
                ApprovalRow(
                    member,
                    onApprove = { waiting.remove(member) },
                    onDecline = { waiting.remove(member) }
                )
            }
        }
    }
}

@Composable
private fun ApprovalRow(member: Member, onApprove: () -> Unit, onDecline: () -> Unit) {
    Column {
        ListItem(
            headlineContent = { Text(member.name) },
            leadingContent = { Avatar(member.initials, member.colorIndex) }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.dp16),
            horizontalArrangement = Arrangement.spacedBy(Spacing.dp8, Alignment.End)
        ) {
            TextButton(onClick = onDecline, shape = MaterialTheme.shapes.medium) {
                Text(stringResource(R.string.people_decline))
            }
            FilledTonalButton(onClick = onApprove, shape = MaterialTheme.shapes.medium) {
                Text(stringResource(R.string.people_approve))
            }
        }
    }
}
