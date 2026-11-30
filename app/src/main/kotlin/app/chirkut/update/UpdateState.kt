package app.chirkut.update

/** How far an update is. [offered] is true where a tap takes the update one step further. */
enum class UpdateStep(val offered: Boolean = false) {
    Unchecked,
    Checking,
    UpToDate,
    CheckFailed,
    Available(offered = true),
    Downloading,
    DownloadFailed(offered = true),
    Downloaded(offered = true)
}

/** [version] is the new version, and empty while none is known. */
data class UpdateState(val step: UpdateStep, val version: String = "")
