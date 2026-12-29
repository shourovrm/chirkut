package app.chirkut.ui.people

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.toBase64Url
import app.chirkut.ui.components.NameDialog
import app.chirkut.ui.components.RowLabel
import app.chirkut.ui.conversation.BarIconButton
import app.chirkut.ui.conversation.rememberEndGuestChat
import app.chirkut.ui.conversation.rememberGuestChat
import app.chirkut.ui.conversation.rememberRemoveContact
import app.chirkut.ui.start.rememberCommunityService
import app.chirkut.ui.start.rememberMembers

private class MenuLine(val label: RowLabel, val onClick: () -> Unit)

/** The less common steps on a person. There is no button when none is possible. */
@Composable
fun PersonMenu(person: KnownPerson, roster: Roster, onGone: () -> Unit) {
    val lines = memberLines(person, roster, onGone) + contactLines(person, onGone)
    if (lines.isNotEmpty()) MoreMenu(lines)
}

/** For a member of the community. */
@Composable
private fun memberLines(person: KnownPerson, roster: Roster, onGone: () -> Unit): List<MenuLine> {
    var renaming by rememberSaveable { mutableStateOf(false) }
    var asking by rememberSaveable { mutableStateOf<MemberChange?>(null) }
    val id = person.rosterId ?: return emptyList()
    if (renaming) EditNameDialog(person.member.key) { renaming = false }
    asking?.let { change ->
        ChangeDialog(change, person.member.name) { confirmed ->
            asking = null
            if (!confirmed) return@ChangeDialog
            roster.apply(change, id)
            if (change == MemberChange.RemoveFromCommunity) onGone()
        }
    }
    val rename = MenuLine(RowLabel(R.string.people_edit_name, R.drawable.ic_edit)) {
        renaming = true
    }
    return listOf(rename) + roster.adminChanges(id).map { change ->
        MenuLine(RowLabel(change.label, change.icon, change.destructive)) { asking = change }
    }
}

// No admin may remove or demote the founder, so their page offers neither.
private fun Roster.adminChanges(id: Int): List<MemberChange> {
    if (!viewerIsAdmin || id == founder) return emptyList()
    val role = if (isAdmin(id)) MemberChange.RemoveAdmin else MemberChange.MakeAdmin
    return listOf(role, MemberChange.RemoveFromCommunity)
}

/** For a guest or a person of another community. */
@Composable
private fun contactLines(person: KnownPerson, onGone: () -> Unit): List<MenuLine> {
    val endChat = rememberEndGuestChat(rememberGuestChat(person.member.key), person.member.name)
    val remove = rememberRemoveContact(person.contact, onGone)
    val lines = mutableListOf<MenuLine>()
    if (endChat != null) {
        lines += MenuLine(RowLabel(R.string.guest_end, R.drawable.ic_close, loss = true), endChat)
    }
    if (remove != null) {
        val label = RowLabel(R.string.contact_remove, R.drawable.ic_person_remove, loss = true)
        lines += MenuLine(label, remove)
    }
    return lines
}

@Composable
private fun MoreMenu(lines: List<MenuLine>) {
    var open by remember { mutableStateOf(false) }
    Box {
        BarIconButton(R.drawable.ic_more_vert, R.string.action_more) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (line in lines) {
                MoreMenuItem(line.label) {
                    open = false
                    line.onClick()
                }
            }
        }
    }
}

@Composable
private fun MoreMenuItem(label: RowLabel, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    DropdownMenuItem(
        text = { Text(stringResource(label.text)) },
        leadingIcon = { Icon(painterResource(label.icon), contentDescription = null) },
        colors = MenuDefaults.itemColors(
            textColor = if (label.loss) colors.error else colors.onSurface,
            leadingIconColor = if (label.loss) colors.error else colors.onSurfaceVariant
        ),
        onClick = onClick
    )
}

/** Changes the name shown on this phone only for the member with this key, as hex. */
@Composable
private fun EditNameDialog(memberKey: String, onClose: () -> Unit) {
    val service = rememberCommunityService()
    val records by rememberMembers()
    val key = memberKey.hexToByteArray()
    val record = records.firstOrNull { it.memberKey == key.toBase64Url() } ?: return
    NameDialog(record.name, R.string.people_custom_name_hint) { chosen ->
        onClose()
        if (chosen == null) return@NameDialog
        // An empty field, or their own name, goes back to following the name they use.
        val customName = chosen.takeIf { it.isNotEmpty() && it != record.profile.name }
        service.changeMembers { mark(key) { it.copy(customName = customName) } }
    }
}
