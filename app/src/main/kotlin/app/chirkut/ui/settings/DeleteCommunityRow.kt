package app.chirkut.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.OwnedServer
import app.chirkut.ui.components.ActionButton
import app.chirkut.ui.components.LossButton
import app.chirkut.ui.components.PageRow
import app.chirkut.ui.components.RowLabel
import app.chirkut.ui.people.ROUTE_ADMINS
import app.chirkut.ui.people.Roster
import app.chirkut.ui.start.rememberCommunity
import app.chirkut.ui.start.rememberCommunityService
import app.chirkut.ui.start.rememberToasting

/** What has to be asked before the owner of the home deletes a community. */
internal enum class DeleteQuestion { Alone, OnlyAdmin, EveryoneTold, FromMyHome }

/** [others] and [otherAdmins] do not count the person deleting. */
internal fun deleteQuestion(others: Int, otherAdmins: Int, hasCopy: Boolean): DeleteQuestion =
    when {
        others == 0 -> DeleteQuestion.Alone
        hasCopy -> DeleteQuestion.FromMyHome
        otherAdmins == 0 -> DeleteQuestion.OnlyAdmin
        else -> DeleteQuestion.EveryoneTold
    }

private class Wording(
    @StringRes val title: Int,
    @StringRes val text: Int?,
    @StringRes val action: Int
)

private fun wordingOf(question: DeleteQuestion) = when (question) {
    DeleteQuestion.Alone -> Wording(R.string.delete_title, null, R.string.delete_action)
    DeleteQuestion.OnlyAdmin ->
        Wording(R.string.delete_title, R.string.delete_only_admin, R.string.delete_in_days)
    DeleteQuestion.EveryoneTold ->
        Wording(R.string.delete_days_title, R.string.delete_told, R.string.delete_action)
    DeleteQuestion.FromMyHome ->
        Wording(R.string.delete_mine_title, R.string.delete_mine, R.string.delete_action)
}

private enum class DeleteAnswer { Delete, ChooseAdmin, Cancel }

/** Lets the owner of [home] delete the shown community from it, after asking. */
@Composable
internal fun DeleteCommunityRow(home: OwnedServer, roster: Roster, nav: SettingsNav) {
    val community by rememberCommunity()
    val record = community ?: return
    val service = rememberCommunityService()
    val perform = rememberToasting()
    var asking by rememberSaveable { mutableStateOf(false) }
    PageRow(
        RowLabel(R.string.delete_community, R.drawable.ic_delete, loss = true),
        onClick = { asking = true }
    )
    if (!asking) return
    val otherAdmins = roster.members.count { roster.isAdmin(it) }
    val question = deleteQuestion(roster.members.size, otherAdmins, record.backup() != null)
    DeleteDialog(question, record.name) { answer ->
        asking = false
        when (answer) {
            DeleteAnswer.Delete -> perform { if (service.deleteFrom(home) == null) nav.toTabs() }
            DeleteAnswer.ChooseAdmin -> nav.open(ROUTE_ADMINS)
            DeleteAnswer.Cancel -> Unit
        }
    }
}

@Composable
private fun DeleteDialog(question: DeleteQuestion, name: String, answer: (DeleteAnswer) -> Unit) {
    val wording = wordingOf(question)
    val offersAdmin = question == DeleteQuestion.OnlyAdmin
    val cancel: @Composable () -> Unit = {
        TextButton(onClick = { answer(DeleteAnswer.Cancel) }) {
            Text(stringResource(R.string.settings_cancel))
        }
    }
    AlertDialog(
        onDismissRequest = { answer(DeleteAnswer.Cancel) },
        title = { Text(stringResource(wording.title, name)) },
        text = wording.text?.let { { Text(stringResource(it)) } },
        confirmButton = {
            // Three answers do not fit beside each other, so they stand one below another.
            Column(horizontalAlignment = Alignment.End) {
                if (offersAdmin) {
                    ActionButton(R.string.delete_choose_admin) {
                        answer(DeleteAnswer.ChooseAdmin)
                    }
                }
                LossButton(wording.action) { answer(DeleteAnswer.Delete) }
                if (offersAdmin) cancel()
            }
        },
        dismissButton = if (offersAdmin) null else cancel
    )
}
