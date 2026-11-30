package app.chirkut.ui.update

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.settings.ValueRow

/** The row in About that checks for a new version, then downloads and installs it. */
@Composable
fun UpdateRow() {
    val updates = appUpdates()
    val state by updates.state.collectAsState()
    if (state.step.offered && isInCall()) {
        ValueRow(R.string.update_download, stringResource(R.string.update_after_call), onClick = {})
        return
    }
    ValueRow(updateAction(state.step), updateLine(state)) {
        if (state.step.offered) updates.proceed() else updates.check()
    }
}
