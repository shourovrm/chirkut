package app.chirkut.ui.update

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.ChirkutApplication
import app.chirkut.R
import app.chirkut.ui.call.LocalCallCenter
import app.chirkut.update.AppUpdates
import app.chirkut.update.UpdateState
import app.chirkut.update.UpdateStep

@Composable
internal fun appUpdates(): AppUpdates =
    (LocalContext.current.applicationContext as ChirkutApplication).updates

/** Whether a call is ringing or running. An update has to wait for its end. */
@Composable
internal fun isInCall(): Boolean {
    val center = LocalCallCenter.current ?: return false
    val call by center.current.collectAsState()
    return call != null
}

/** Says how far the update is, or null before the first check. */
@Composable
internal fun updateLine(state: UpdateState): String? = when (state.step) {
    UpdateStep.Unchecked -> null
    UpdateStep.Checking -> stringResource(R.string.update_checking)
    UpdateStep.UpToDate -> stringResource(R.string.update_none)
    UpdateStep.CheckFailed -> stringResource(R.string.update_check_failed)
    UpdateStep.Available -> stringResource(R.string.update_available, state.version)
    UpdateStep.Downloading -> stringResource(R.string.update_downloading, state.version)
    UpdateStep.DownloadFailed -> stringResource(R.string.update_download_failed, state.version)
    UpdateStep.Downloaded -> stringResource(R.string.update_downloaded, state.version)
}

/** What a tap does: check, download or install. */
internal fun updateAction(step: UpdateStep): Int = when {
    step == UpdateStep.Downloaded -> R.string.update_install
    step.offered -> R.string.update_download
    else -> R.string.update_check
}
