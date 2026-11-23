package app.chirkut.media

import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Removes the copies of photos and files that arrived more than [days] days ago. Each copy sits
 * in its own folder, which changes only when a copy arrives or is removed, so the folder's time
 * is the arrival time. The message stays, and opening it downloads the copy again.
 */
fun removeMediaOlderThan(folder: File, days: Int) {
    val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days.toLong())
    for (copyFolder in folder.listFiles().orEmpty()) {
        if (copyFolder.lastModified() < cutoff) {
            check(copyFolder.deleteRecursively()) { "cannot remove $copyFolder" }
        }
    }
}
