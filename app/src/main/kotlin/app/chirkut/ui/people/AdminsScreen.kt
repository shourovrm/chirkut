package app.chirkut.ui.people

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.sample.Member
import app.chirkut.ui.components.MemberAvatar
import app.chirkut.ui.components.RowName

/** The admins; a tap opens the page of one. An admin can add one more. */
@Composable
fun AdminsScreen(onBack: () -> Unit, onOpenPerson: (memberKey: String) -> Unit) {
    val roster = rememberRoster()
    var picking by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = { BackTopBar(onBack, stringResource(R.string.section_admins)) },
        floatingActionButton = {
            if (roster.viewerIsAdmin) AddAdminButton(onClick = { picking = true })
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding)) {
            items(roster.admins) { id ->
                val member = roster.member(id)
                // This member has no page of their own.
                val onOpen = { onOpenPerson(member.key) }.takeIf { id in roster.members }
                AdminRow(member, onOpen)
            }
        }
    }
    if (picking) {
        AdminPicker(
            candidates = roster.members.filterNot { roster.isAdmin(it) }
                .map { it to roster.member(it) },
            onPick = { id ->
                roster.makeAdmin(id)
                picking = false
            },
            onDismiss = { picking = false }
        )
    }
}

@Composable
private fun AddAdminButton(onClick: () -> Unit) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        icon = {
            // Material hides the text of this button from screen readers.
            Icon(
                painter = painterResource(R.drawable.ic_person_add),
                contentDescription = stringResource(R.string.people_add_admin)
            )
        },
        text = { Text(stringResource(R.string.people_add_admin)) }
    )
}

@Composable
private fun AdminRow(member: Member, onOpen: (() -> Unit)?) {
    ListItem(
        headlineContent = { RowName(member.name) },
        modifier = Modifier.clickable(enabled = onOpen != null) { onOpen?.invoke() },
        leadingContent = { MemberAvatar(member) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminPicker(
    candidates: List<Pair<Int, Member>>,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn {
            items(candidates) { (id, member) ->
                ListItem(
                    headlineContent = { Text(member.name) },
                    modifier = Modifier.clickable { onPick(id) },
                    leadingContent = { MemberAvatar(member) }
                )
            }
        }
    }
}
