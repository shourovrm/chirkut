package app.chirkut.update

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "AppUpdates"
private const val CHECK_EVERY_MILLIS = 6 * 60 * 60 * 1000L

/**
 * Finds, downloads and installs a newer version of the app. ChirkutApplication keeps one.
 * Installing ends the app, so the installer is not opened while [inCall] is true.
 */
class AppUpdates(
    context: Context,
    private val installed: String,
    private val inCall: () -> Boolean
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val download = ApkDownload(context)
    private val current = MutableStateFlow(UpdateState(UpdateStep.Unchecked))
    private var checkedAt: Long? = null
    private var apk: Uri? = null

    val state: StateFlow<UpdateState> = current.asStateFlow()

    /** Checks when the last check that worked is some hours ago. */
    fun checkWhenDue() {
        val last = checkedAt
        val due = last == null || SystemClock.elapsedRealtime() - last >= CHECK_EVERY_MILLIS
        if (due) check()
    }

    fun check() {
        val busy = setOf(UpdateStep.Checking, UpdateStep.Downloading, UpdateStep.Downloaded)
        if (current.value.step in busy) return
        current.value = UpdateState(UpdateStep.Checking)
        scope.launch { current.value = findUpdate() }
    }

    /** Takes an offered update one step further: downloads it, or installs what was downloaded. */
    fun proceed() {
        val (step, version) = current.value
        if (!step.offered) return
        if (step == UpdateStep.Downloaded) {
            install()
            return
        }
        // Set before the download starts, so that a second tap does not start another.
        current.value = UpdateState(UpdateStep.Downloading, version)
        scope.launch { fetch(version) }
    }

    private suspend fun findUpdate(): UpdateState = try {
        val latest = latestVersion()
        checkedAt = SystemClock.elapsedRealtime()
        if (latest != null && isNewer(latest, installed)) {
            UpdateState(UpdateStep.Available, latest)
        } else {
            UpdateState(UpdateStep.UpToDate)
        }
    } catch (failure: IOException) {
        Log.w(TAG, "The check for a new version failed", failure)
        UpdateState(UpdateStep.CheckFailed)
    }

    private suspend fun fetch(version: String) {
        apk = download.fetch(version)
        val step = if (apk == null) UpdateStep.DownloadFailed else UpdateStep.Downloaded
        current.value = UpdateState(step, version)
        install()
    }

    private fun install() {
        if (!inCall()) apk?.let { download.install(it) }
    }
}
