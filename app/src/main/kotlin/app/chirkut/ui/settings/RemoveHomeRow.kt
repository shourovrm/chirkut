package app.chirkut.ui.settings

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.HomeCommunity
import app.chirkut.ui.components.LossButton
import app.chirkut.ui.components.PageRow
import app.chirkut.ui.components.RowLabel
import app.chirkut.ui.components.shortAddress

/** Starts removing the home at [origin]. A home can go only once it is empty. */
@Composable
internal fun RemoveHomeRow(origin: String, contents: HomeContents, nav: SettingsNav) {
    var asking by rememberSaveable { mutableStateOf(false) }
    PageRow(
        RowLabel(R.string.home_remove, R.drawable.ic_delete, loss = true),
        onClick = { asking = true }
    )
    if (!asking) return
    val close = { asking = false }
    when (contents) {
        HomeContents.Reading -> Unit
        is HomeContents.Failed -> NoticeDialog(
            stringResource(R.string.home_remove),
            stringResource(contents.problem.message),
            close
        )
        is HomeContents.Listed -> if (contents.communities.isEmpty()) {
            RemoveDialog(origin, close) {
                close()
                nav.open(removeHomeRoute(origin))
            }
        } else {
            NotEmptyDialog(contents.communities, close)
        }
    }
}

/** Says which communities have to go before the home can. */
@Composable
internal fun NotEmptyDialog(communities: List<HomeCommunity>, onClose: () -> Unit) {
    val names = communities.joinToString { it.name }
    NoticeDialog(
        stringResource(R.string.home_not_empty),
        stringResource(R.string.home_delete_first, names),
        onClose
    )
}

@Composable
private fun NoticeDialog(title: String, text: String, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = onClose) { Text(stringResource(R.string.action_ok)) }
        }
    )
}

@Composable
private fun RemoveDialog(origin: String, onClose: () -> Unit, onContinue: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.home_remove_title)) },
        text = { Text(stringResource(R.string.home_remove_text, shortAddress(origin))) },
        confirmButton = { LossButton(R.string.action_continue, onContinue) },
        dismissButton = {
            TextButton(onClick = onClose) { Text(stringResource(R.string.settings_cancel)) }
        }
    )
}
