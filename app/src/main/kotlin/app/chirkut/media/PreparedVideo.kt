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
 * Makes the picked video ready to send. A video that fits is copied as it is; a bigger one is
 * re-encoded as planVideo says. Throws IOException when that fails.
 */
suspend fun prepareVideo(context: Context, source: Uri): PreparedVideo =
    withContext(Dispatchers.IO) {
        val durationMillis = durationOf(context, source)
        val plan = planVideo(sizeOf(context, source), durationMillis)
        if (plan == null) {
            val stored = copyIntoApp(context, source)
            val seconds = seconds(durationMillis)
            return@withContext PreparedVideo(stored.file, seconds, keptMinutes = null)
        }
        encodeWithin(context, source, plan)
    }

// Encodes, and cuts a few seconds more while the result is still over the limit.
private suspend fun encodeWithin(context: Context, source: Uri, first: VideoPlan): PreparedVideo {
    val name = File(displayName(context, source)).nameWithoutExtension + ".mp4"
    val output = newAttachmentFile(context, name)
    var plan = first
    while (plan.keptMillis > 0) {
        output.delete()
        context.transcodeVideo(source, output, plan)
        if (output.length() <= SEND_LIMIT_BYTES) {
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
