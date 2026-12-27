package app.chirkut.ui.people

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.components.MemberAvatar

/** The people this person blocked, each with Unblock. */
@Composable
fun BlockedScreen(onBack: () -> Unit) {
    val roster = rememberRoster()
    val blocked = roster.blocked
    Scaffold(
        topBar = { BackTopBar(onBack, stringResource(R.string.settings_blocked)) }
    ) { padding ->
        if (blocked.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.phone_nobody_blocked),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }
        LazyColumn(Modifier.padding(padding)) {
            items(blocked) { id -> BlockedRow(id, roster) }
        }
    }
}

@Composable
private fun BlockedRow(id: Int, roster: Roster) {
    val member = roster.member(id)
    ListItem(
        headlineContent = { Text(member.name) },
        leadingContent = { MemberAvatar(member) },
        trailingContent = {
            FilledTonalButton(
                onClick = { roster.unblock(id) },
                shape = MaterialTheme.shapes.medium
            ) {
                Text(stringResource(R.string.phone_unblock))
            }
        }
    )
}
