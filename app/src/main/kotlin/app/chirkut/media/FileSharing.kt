package app.chirkut.media

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File

private const val TAG = "FileSharing"
private const val ANY_TYPE = "*/*"

/** Starts the intent. False means no app on the phone can handle it. */
fun startIfPossible(context: Context, intent: Intent): Boolean {
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Log.w(TAG, "no app for " + intent.action, e)
        return false
    }
    return true
}

fun openWithAnotherApp(context: Context, file: File): Boolean {
    val view = Intent(Intent.ACTION_VIEW)
        .setDataAndType(contentUri(context, file), mimeType(file))
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    return startIfPossible(context, view)
}

fun shareFile(context: Context, file: File): Boolean {
    val send = Intent(Intent.ACTION_SEND)
        .setType(mimeType(file))
        .putExtra(Intent.EXTRA_STREAM, contentUri(context, file))
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    return startIfPossible(context, Intent.createChooser(send, null))
}

/** Writes a copy to the place the person chose. Blocks, so call it off the main thread. */
fun saveCopy(context: Context, file: File, destination: Uri) {
    val output = requireNotNull(context.contentResolver.openOutputStream(destination)) {
        "cannot open $destination"
    }
    output.use { to -> file.inputStream().use { from -> from.copyTo(to) } }
}

// The authority is the one the manifest gives the FileProvider: the application id and ".files".
private fun contentUri(context: Context, file: File): Uri =
    FileProvider.getUriForFile(context, context.packageName + ".files", file)

private fun mimeType(file: File): String =
    MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: ANY_TYPE
