package app.chirkut.ui.people

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.components.ActionButton
import app.chirkut.ui.components.LossButton

/** A step on a member that asks once before it acts. The title takes the member's name. */
enum class MemberChange(
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    @StringRes val title: Int,
    @StringRes val body: Int,
    val destructive: Boolean = false
) {
    Block(
        label = R.string.people_block,
        icon = R.drawable.ic_block,
        title = R.string.people_block_title,
        body = R.string.people_block_body,
        destructive = true
    ),
    MakeAdmin(
        label = R.string.people_make_admin,
        icon = R.drawable.ic_admin_panel_settings,
        title = R.string.people_make_admin_title,
        body = R.string.people_make_admin_body
    ),
    RemoveAdmin(
        label = R.string.people_remove_admin,
        icon = R.drawable.ic_admin_panel_settings,
        title = R.string.people_remove_admin_title,
        body = R.string.people_remove_admin_body
    ),
    RemoveFromCommunity(
        label = R.string.people_remove,
        icon = R.drawable.ic_person_remove,
        title = R.string.people_remove_title,
        body = R.string.people_remove_body,
        destructive = true
    )
}

/** Asks before the [change] is made to the member called [name]. */
@Composable
fun ChangeDialog(change: MemberChange, name: String, answer: (Boolean) -> Unit) {
    AlertDialog(
        onDismissRequest = { answer(false) },
        confirmButton = {
            if (change.destructive) {
                LossButton(change.label) { answer(true) }
            } else {
                ActionButton(change.label) { answer(true) }
            }
        },
        dismissButton = {
            TextButton(onClick = { answer(false) }) { Text(stringResource(R.string.people_cancel)) }
        },
        title = { Text(stringResource(change.title, name)) },
        text = { Text(stringResource(change.body)) }
    )
}
