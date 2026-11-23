package app.chirkut.ui.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.math.max

private const val LOG_TAG = "ProfilePhoto"
private const val PHOTO_SIDE = 512
private const val JPEG_QUALITY = 90
private const val QUARTER_TURN = 90f
private const val HALF_TURN = 180f
private const val THREE_QUARTER_TURN = 270f

/**
 * Stores the picture at [uri] in [file] in the app's files as a small JPEG and returns it
 * decoded for showing. The old picture stays until the new one has been read, so a
 * failure loses nothing.
 */
internal fun storePhoto(context: Context, uri: Uri, file: File): Bitmap? {
    val pending = File(file.path + ".pending")
    return try {
        copyPicture(context, uri, pending)
        val bitmap = decodePhoto(pending)
        // Others get this file: scaled down, upright and without the camera's metadata.
        pending.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
        Files.move(pending.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        bitmap
    } catch (failure: IOException) {
        Log.w(LOG_TAG, "Could not store the picture at $uri", failure)
        pending.delete()
        null
    }
}

private fun copyPicture(context: Context, uri: Uri, target: File) {
    val input = context.contentResolver.openInputStream(uri)
        ?: throw IOException("Cannot open $uri")
    input.use { source -> target.outputStream().use { source.copyTo(it) } }
}

/** The stored picture, or null when none was chosen yet. */
internal fun loadPhoto(file: File): Bitmap? {
    if (!file.exists()) return null
    return try {
        decodePhoto(file)
    } catch (failure: IOException) {
        Log.w(LOG_TAG, "Could not read the stored picture ${file.path}", failure)
        null
    }
}

// At most PHOTO_SIDE pixels on the long side, turned upright.
private fun decodePhoto(file: File): Bitmap {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    val options = BitmapFactory.Options().apply {
        inSampleSize = max(1, max(bounds.outWidth, bounds.outHeight) / PHOTO_SIDE)
    }
    val bitmap = BitmapFactory.decodeFile(file.path, options)
        ?: throw IOException("Cannot decode the picture ${file.path}")
    val turn = Matrix().apply { postRotate(degreesToTurn(file)) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, turn, true)
}

private fun degreesToTurn(file: File): Float {
    val exif = ExifInterface(file.path)
    return when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, 0)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> QUARTER_TURN
        ExifInterface.ORIENTATION_ROTATE_180 -> HALF_TURN
        ExifInterface.ORIENTATION_ROTATE_270 -> THREE_QUARTER_TURN
        else -> 0f
    }
}
