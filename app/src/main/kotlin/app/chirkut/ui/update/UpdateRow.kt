package app.chirkut.ui.update

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R

/** The row in About that checks for a new version, then downloads and installs it. */
@Composable
fun UpdateRow() {
    val updates = appUpdates()
    val state by updates.state.collectAsState()
    if (state.step.offered && isInCall()) {
        UpdateItem(R.string.update_download, stringResource(R.string.update_after_call), onClick = {
        })
        return
    }
    UpdateItem(updateAction(state.step), updateLine(state)) {
        if (state.step.offered) updates.proceed() else updates.check()
    }
}

// How an update stands takes a whole line, so it is under the label and not beside it.
@Composable
private fun UpdateItem(@StringRes label: Int, line: String?, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(label)) },
        supportingContent = line?.let { { Text(it) } },
        modifier = Modifier.clickable(onClick = onClick)
    )
}
