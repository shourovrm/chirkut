package app.chirkut.media

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MILLIS_PER_SECOND = 1000L
private const val SECONDS_PER_MINUTE = 60

/** A video ready to send. [keptMinutes] is set when the video was cut to fit. */
class PreparedVideo(val file: File, val seconds: Int, val keptMinutes: Int?)

/**
 * Makes the picked video ready to send, without its location, device details and times. A
 * video that fits is copied and cleaned in place; a bigger one, or one that is not MP4 and
 * cannot be cleaned in place, is re-encoded as planVideo says. Throws IOException when that
 * fails; a video that could not be cleaned is never returned.
 */
suspend fun prepareVideo(context: Context, source: Uri): PreparedVideo =
    withContext(Dispatchers.IO) {
        val durationMillis = durationOf(context, source)
        val plan = planVideo(sizeOf(context, source), durationMillis)
        if (plan == null) {
            copyClean(context, source, durationMillis)
        } else {
            encodeWithin(context, source, plan)
        }
    }

private suspend fun copyClean(context: Context, source: Uri, durationMillis: Long): PreparedVideo {
    val stored = copyIntoApp(context, source)
    if (removeVideoMetadata(stored.file)) {
        return PreparedVideo(stored.file, seconds(durationMillis), keptMinutes = null)
    }
    stored.file.delete()
    return encodeWithin(context, source, planEncoding(durationMillis))
}

// Encodes, and cuts a few seconds more while the result is still over the limit.
private suspend fun encodeWithin(context: Context, source: Uri, first: VideoPlan): PreparedVideo {
    val name = File(displayName(context, source)).nameWithoutExtension + ".mp4"
    val output = newAttachmentFile(context, name)
    var plan = first
    while (plan.keptMillis > 0) {
        output.delete()
        context.transcodeVideo(source, output, plan)
        if (!removeVideoMetadata(output)) throw IOException("the encoded video is not MP4")
        if (output.length() <= MAX_FILE_BYTES) {
            val minutes = (plan.keptMillis / MILLIS_PER_SECOND).toInt() / SECONDS_PER_MINUTE
            return PreparedVideo(output, seconds(plan.keptMillis), minutes.takeIf { plan.cut })
        }
        plan = plan.shorter()
    }
    throw IOException("the video does not fit even when cut")
}

private fun seconds(millis: Long): Int = (millis / MILLIS_PER_SECOND).toInt()

private fun sizeOf(context: Context, source: Uri): Long {
    val descriptor = context.contentResolver.openAssetFileDescriptor(source, "r")
        ?: throw IOException("cannot open $source")
    return descriptor.use { it.length }
}

private fun durationOf(context: Context, source: Uri): Long {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(context, source)
        val text = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
        return text?.toLongOrNull() ?: throw IOException("cannot read the length of $source")
    } finally {
        retriever.release()
    }
}
