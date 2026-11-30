package app.chirkut.update

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import app.chirkut.media.startIfPossible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val APK_TYPE = "application/vnd.android.package-archive"
private const val FOLDER = "updates"
private const val POLL_MILLIS = 1_000L

/** Downloads an update with Android's download manager, which shows the progress. */
class ApkDownload(private val context: Context) {
    private val manager = context.getSystemService(DownloadManager::class.java)

    /** The downloaded APK of [version], or null when the download failed or was cancelled. */
    suspend fun fetch(version: String): Uri? = withContext(Dispatchers.IO) {
        removeOldDownloads()
        val address = Uri.parse(apkAddress(version, Build.SUPPORTED_ABIS.first()))
        val request = DownloadManager.Request(address)
            .setMimeType(APK_TYPE)
            .setTitle("Chirkut $version")
            .setDestinationInExternalFilesDir(context, FOLDER, "chirkut-$version.apk")
        val id = manager.enqueue(request)
        val ends = setOf(DownloadManager.STATUS_SUCCESSFUL, DownloadManager.STATUS_FAILED)
        var status = statusOf(id)
        while (status !in ends) {
            delay(POLL_MILLIS)
            status = statusOf(id)
        }
        manager.getUriForDownloadedFile(id).takeIf { status == DownloadManager.STATUS_SUCCESSFUL }
    }

    /** Opens Android's installer. It refuses an APK that is not signed with Chirkut's key. */
    fun install(apk: Uri) {
        val view = Intent(Intent.ACTION_VIEW)
            .setDataAndType(apk, APK_TYPE)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        startIfPossible(context, view)
    }

    // A download the person cancelled is no longer listed.
    private fun statusOf(id: Long): Int =
        manager.query(DownloadManager.Query().setFilterById(id)).use { rows ->
            if (!rows.moveToFirst()) return DownloadManager.STATUS_FAILED
            rows.getInt(rows.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
        }

    // The app downloads nothing else this way. Removing a download deletes its file too.
    private fun removeOldDownloads() {
        manager.query(DownloadManager.Query()).use { rows ->
            val id = rows.getColumnIndexOrThrow(DownloadManager.COLUMN_ID)
            while (rows.moveToNext()) manager.remove(rows.getLong(id))
        }
    }
}
