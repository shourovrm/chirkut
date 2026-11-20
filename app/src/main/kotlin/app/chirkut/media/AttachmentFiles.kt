package app.chirkut.media

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

private const val ATTACHMENTS = "attachments"
private const val DEFAULT_NAME = "file"

/** A picked photo or file, copied into the app's own files. */
data class StoredAttachment(val file: File, val bytes: Long)

/** Makes the path of a new file in its own folder, so the file keeps its real name. */
fun newAttachmentFile(context: Context, name: String): File {
    val folder = File(context.filesDir, ATTACHMENTS + "/" + System.currentTimeMillis())
    check(folder.isDirectory || folder.mkdirs()) { "cannot create $folder" }
    return File(folder, name)
}

/** Copies what the person picked. Blocks, so call it off the main thread. */
fun copyIntoApp(context: Context, source: Uri): StoredAttachment {
    val file = newAttachmentFile(context, displayName(context, source))
    val input = requireNotNull(context.contentResolver.openInputStream(source)) {
        "cannot open $source"
    }
    input.use { from -> file.outputStream().use { to -> from.copyTo(to) } }
    return StoredAttachment(file, file.length())
}

internal fun displayName(context: Context, uri: Uri): String {
    val columns = arrayOf(OpenableColumns.DISPLAY_NAME)
    val name = context.contentResolver.query(uri, columns, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
    return File(name ?: uri.lastPathSegment ?: DEFAULT_NAME).name
}
