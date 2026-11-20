package app.chirkut.media

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import java.io.File
import java.io.IOException

private const val GALLERY_FOLDER = "Chirkut"

/**
 * Copies a photo or video into the phone's gallery: Pictures/Chirkut or Movies/Chirkut. Throws
 * IOException when that fails. Blocks, so call it off the main thread. Before Android 10 the
 * phone must have given the storage permission.
 */
fun saveToGallery(context: Context, file: File) {
    val type = mimeType(file)
    val folder = if (type.startsWith("video/")) {
        Environment.DIRECTORY_MOVIES
    } else {
        Environment.DIRECTORY_PICTURES
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        context.saveWithMediaStore(file, type, "$folder/$GALLERY_FOLDER")
    } else {
        context.saveInFolder(file, type, folder)
    }
}

@RequiresApi(Build.VERSION_CODES.Q)
private fun Context.saveWithMediaStore(file: File, type: String, path: String) {
    val collection = if (type.startsWith("video/")) {
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    } else {
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    }
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
        put(MediaStore.MediaColumns.MIME_TYPE, type)
        put(MediaStore.MediaColumns.RELATIVE_PATH, path)
        put(MediaStore.MediaColumns.IS_PENDING, 1)
    }
    val resolver = contentResolver
    val target = resolver.insert(collection, values) ?: throw IOException("cannot add $file")
    val output = resolver.openOutputStream(target) ?: throw IOException("cannot write $target")
    output.use { to -> file.inputStream().use { from -> from.copyTo(to) } }
    values.clear()
    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
    resolver.update(target, values, null, null)
}

// Android 9 and older have no relative path: the copy goes into the public folder and the
// media scanner then adds it to the gallery.
private fun Context.saveInFolder(file: File, type: String, folder: String) {
    val directory = File(Environment.getExternalStoragePublicDirectory(folder), GALLERY_FOLDER)
    if (!directory.isDirectory && !directory.mkdirs()) throw IOException("cannot create $directory")
    val copy = file.copyTo(File(directory, file.name), overwrite = true)
    MediaScannerConnection.scanFile(this, arrayOf(copy.path), arrayOf(type), null)
}
