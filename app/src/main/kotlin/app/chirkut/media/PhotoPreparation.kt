package app.chirkut.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.media.ExifInterface
import java.io.File
import java.io.IOException

private const val JPEG_QUALITY = 95
private const val JPEG_TYPE = "image/jpeg"
private const val GIF_TYPE = "image/gif"
private const val LARGEST_SAMPLE_SIZE = 64

// Everything that says where, when, with what or by whom a photo was taken, including the
// fractions of a second and the time zone offsets of its dates. The picture's own facts (size,
// orientation, colour) stay.
private val IDENTIFYING_TAGS = listOf(
    ExifInterface.TAG_GPS_LATITUDE,
    ExifInterface.TAG_GPS_LATITUDE_REF,
    ExifInterface.TAG_GPS_LONGITUDE,
    ExifInterface.TAG_GPS_LONGITUDE_REF,
    ExifInterface.TAG_GPS_ALTITUDE,
    ExifInterface.TAG_GPS_ALTITUDE_REF,
    ExifInterface.TAG_GPS_TIMESTAMP,
    ExifInterface.TAG_GPS_DATESTAMP,
    ExifInterface.TAG_GPS_PROCESSING_METHOD,
    ExifInterface.TAG_GPS_AREA_INFORMATION,
    ExifInterface.TAG_GPS_SPEED,
    ExifInterface.TAG_GPS_SPEED_REF,
    ExifInterface.TAG_GPS_TRACK,
    ExifInterface.TAG_GPS_TRACK_REF,
    ExifInterface.TAG_GPS_IMG_DIRECTION,
    ExifInterface.TAG_GPS_IMG_DIRECTION_REF,
    ExifInterface.TAG_GPS_DEST_LATITUDE,
    ExifInterface.TAG_GPS_DEST_LATITUDE_REF,
    ExifInterface.TAG_GPS_DEST_LONGITUDE,
    ExifInterface.TAG_GPS_DEST_LONGITUDE_REF,
    ExifInterface.TAG_GPS_DEST_BEARING,
    ExifInterface.TAG_GPS_DEST_BEARING_REF,
    ExifInterface.TAG_GPS_DEST_DISTANCE,
    ExifInterface.TAG_GPS_DEST_DISTANCE_REF,
    ExifInterface.TAG_GPS_MAP_DATUM,
    ExifInterface.TAG_GPS_SATELLITES,
    ExifInterface.TAG_GPS_STATUS,
    ExifInterface.TAG_MAKE,
    ExifInterface.TAG_MODEL,
    ExifInterface.TAG_SOFTWARE,
    ExifInterface.TAG_ARTIST,
    ExifInterface.TAG_COPYRIGHT,
    // No constant in the platform class for the names from here to the dates; a phone that does
    // not know one ignores it.
    "CameraOwnerName",
    "BodySerialNumber",
    "LensMake",
    "LensModel",
    "LensSerialNumber",
    "Xmp",
    ExifInterface.TAG_IMAGE_UNIQUE_ID,
    ExifInterface.TAG_IMAGE_DESCRIPTION,
    ExifInterface.TAG_USER_COMMENT,
    ExifInterface.TAG_MAKER_NOTE,
    ExifInterface.TAG_DATETIME,
    ExifInterface.TAG_DATETIME_ORIGINAL,
    ExifInterface.TAG_DATETIME_DIGITIZED,
    "SubSecTime",
    "SubSecTimeOriginal",
    "SubSecTimeDigitized",
    "OffsetTime",
    "OffsetTimeOriginal",
    "OffsetTimeDigitized"
)

/**
 * Makes a copied photo ready to send, without its identifying metadata. Up to the send limit
 * the picture stays as it is: a JPEG is cleaned in place (its tags, then its XMP, IPTC and
 * comment segments and anything after its end), a GIF is cleaned in place and keeps its
 * animation, and any other format (PNG, WebP, HEIC, BMP) is re-encoded at full resolution
 * as high-quality JPEG, because the platform ExifInterface cannot rewrite it. Over the limit the
 * photo is re-encoded as JPEG, scaled down until it fits. Throws IOException when that fails.
 * Blocks, so call it off the main thread.
 */
fun preparePhoto(context: Context, photo: File): StoredAttachment {
    val type = imageType(photo)
    val ready = when {
        photo.length() > MAX_FILE_BYTES -> encodeToFit(context, photo)
        type == JPEG_TYPE -> photo.also(::cleanJpeg)
        type == GIF_TYPE -> photo.also(::removeGifMetadata)
        else -> encodeJpeg(context, photo, sampleSize = 1)
    }
    if (ready != photo) photo.delete()
    return StoredAttachment(ready, ready.length())
}

private fun imageType(photo: File): String? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(photo.path, bounds)
    return bounds.outMimeType
}

private fun cleanJpeg(photo: File) {
    val exif = ExifInterface(photo.path)
    for (tag in IDENTIFYING_TAGS) exif.setAttribute(tag, null)
    exif.saveAttributes()
    // ExifInterface leaves the XMP and IPTC segments and a motion photo's video as they were.
    removeJpegMetadata(photo)
}

// Halves the picture's sides, one step at a time, until the JPEG fits.
private fun encodeToFit(context: Context, photo: File): File {
    var sampleSize = 1
    while (sampleSize <= LARGEST_SAMPLE_SIZE) {
        val encoded = encodeJpeg(context, photo, sampleSize)
        if (encoded.length() <= MAX_FILE_BYTES) return encoded
        encoded.delete()
        sampleSize *= 2
    }
    throw IOException("the photo does not fit even when scaled down")
}

private fun encodeJpeg(context: Context, photo: File, sampleSize: Int): File {
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val decoded = BitmapFactory.decodeFile(photo.path, options)
        ?: throw IOException("cannot read the photo ${photo.name}")
    val picture = onWhite(upright(decoded, photo))
    val output = newAttachmentFile(context, photo.nameWithoutExtension + ".jpg")
    output.outputStream().use { picture.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
    return output
}

// JPEG has no transparency, so a see-through picture is drawn on white.
private fun onWhite(picture: Bitmap): Bitmap {
    if (!picture.hasAlpha()) return picture
    val flat = Bitmap.createBitmap(picture.width, picture.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(flat)
    canvas.drawColor(Color.WHITE)
    canvas.drawBitmap(picture, 0f, 0f, null)
    return flat
}
