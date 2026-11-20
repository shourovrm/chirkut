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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.sample.Member
import app.chirkut.sample.SampleData
import app.chirkut.ui.components.Avatar

/** The admins, as member ids, and a picker that adds one more. */
@Composable
fun AdminsScreen(onBack: () -> Unit) {
    val adminIds = remember {
        SampleData.members.indices.filter { SampleData.members[it].admin }.toMutableStateList()
    }
    var picking by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = { BackTopBar(onBack, stringResource(R.string.section_admins)) },
        floatingActionButton = { AddAdminButton(onClick = { picking = true }) }
    ) { padding ->
        LazyColumn(Modifier.padding(padding)) {
            items(adminIds) { id ->
                AdminRow(SampleData.members[id], isFounder = id == PeopleSample.FOUNDER_ID)
            }
        }
    }
    if (picking) {
        val candidates = SampleData.members.indices.filterNot { it in adminIds }
        AdminPicker(
            candidates,
            onPick = { id ->
                adminIds.add(id)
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
        icon = { Icon(painterResource(R.drawable.ic_person_add), contentDescription = null) },
        text = { Text(stringResource(R.string.people_add_admin)) }
    )
}

@Composable
private fun AdminRow(member: Member, isFounder: Boolean) {
    ListItem(
        headlineContent = { Text(member.name) },
        supportingContent = if (isFounder) {
            { Text(stringResource(R.string.people_founder)) }
        } else {
            null
        },
        leadingContent = { Avatar(member.initials, member.colorIndex) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminPicker(candidates: List<Int>, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn {
            items(candidates) { id ->
                val member = SampleData.members[id]
                ListItem(
                    headlineContent = { Text(member.name) },
                    modifier = Modifier.clickable { onPick(id) },
                    leadingContent = { Avatar(member.initials, member.colorIndex) }
                )
            }
        }
    }
}
