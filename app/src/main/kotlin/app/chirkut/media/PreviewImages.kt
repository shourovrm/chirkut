package app.chirkut.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.os.ParcelFileDescriptor
import android.util.Log
import java.io.File
import java.io.IOException

private const val TAG = "PreviewImages"
private const val QUARTER_TURN = 90f
private const val HALF_TURN = 180f
private const val THREE_QUARTER_TURN = 270f

/** The photo scaled down to about maxWidth pixels across. Call it off the main thread. */
fun decodePhoto(file: File, maxWidth: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    val options = BitmapFactory.Options().apply {
        inSampleSize = sampleSize(bounds.outWidth, maxWidth)
    }
    val bitmap = BitmapFactory.decodeFile(file.path, options) ?: return null
    return upright(bitmap, file)
}

// The decoder only halves the picture, so the result is between maxWidth and twice that.
private fun sampleSize(width: Int, maxWidth: Int): Int {
    var size = 1
    while (width / (size * 2) >= maxWidth) size *= 2
    return size
}

internal fun upright(bitmap: Bitmap, file: File): Bitmap {
    val degrees = rotationOf(file)
    if (degrees == 0f) return bitmap
    val turn = Matrix().apply { postRotate(degrees) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, turn, true)
}

private fun rotationOf(file: File): Float {
    val orientation = try {
        ExifInterface(file.path)
            .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    } catch (e: IOException) {
        Log.w(TAG, "cannot read the orientation of $file", e)
        ExifInterface.ORIENTATION_NORMAL
    }
    return when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> QUARTER_TURN
        ExifInterface.ORIENTATION_ROTATE_180 -> HALF_TURN
        ExifInterface.ORIENTATION_ROTATE_270 -> THREE_QUARTER_TURN
        else -> 0f
    }
}

/** The first page of a PDF, width pixels across, on a background colour. Off the main thread. */
fun renderFirstPage(file: File, width: Int, background: Int): Bitmap? {
    try {
        val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        return descriptor.use { drawFirstPage(PdfRenderer(it), width, background) }
    } catch (e: IOException) {
        Log.w(TAG, "cannot draw the first page of $file", e)
    } catch (e: SecurityException) {
        Log.w(TAG, "cannot draw the first page of $file", e)
    }
    return null
}

private fun drawFirstPage(renderer: PdfRenderer, width: Int, background: Int): Bitmap? =
    renderer.use {
        if (it.pageCount == 0) return@use null
        it.openPage(0).use { page ->
            val height = width * page.height / page.width
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(background)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap
        }
    }
