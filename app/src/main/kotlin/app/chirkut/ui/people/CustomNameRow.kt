package app.chirkut.ui.people

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.fromBase64Url
import app.chirkut.ui.start.rememberCommunityService

/** Shows the name chosen on this phone for a member, and changes it. */
@Composable
fun CustomNameRow(memberId: Int) {
    val service = rememberCommunityService()
    val records by service.memberRecords.collectAsState(initial = emptyList())
    val member = records.getOrNull(memberId) ?: return
    var editing by rememberSaveable { mutableStateOf(false) }
    val content = RowContent(
        R.drawable.ic_edit,
        R.string.people_custom_name,
        member.marks.customName
    )
    InfoRow(content, onClick = { editing = true })
    if (editing) {
        CustomNameDialog(member.name, member.profile.name) { chosen ->
            editing = false
            if (chosen == null) return@CustomNameDialog
            // An empty field, or their own name, goes back to following the name they use.
            val customName = chosen.trim().takeIf { it.isNotEmpty() && it != member.profile.name }
            service.changeMembers {
                mark(member.memberKey.fromBase64Url()) { it.copy(customName = customName) }
            }
        }
    }
}

/** [answer] gets the text that was saved, or null when the person cancelled. */
@Composable
private fun CustomNameDialog(shown: String, ownName: String, answer: (String?) -> Unit) {
    var name by rememberSaveable { mutableStateOf(shown) }
    AlertDialog(
        onDismissRequest = { answer(null) },
        title = { Text(stringResource(R.string.people_custom_name)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text(ownName) },
                supportingText = { Text(stringResource(R.string.people_custom_name_hint)) },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = { answer(name) }) { Text(stringResource(R.string.people_save)) }
        },
        dismissButton = {
            TextButton(onClick = { answer(null) }) { Text(stringResource(R.string.people_cancel)) }
        }
    )
}
