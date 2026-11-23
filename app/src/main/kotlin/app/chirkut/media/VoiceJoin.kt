package app.chirkut.media

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** Joins voice recordings, one after the other, into [output] as AAC. Throws IOException. */
@androidx.annotation.OptIn(UnstableApi::class)
suspend fun Context.joinVoice(parts: List<File>, output: File) {
    val items = parts.map {
        EditedMediaItem.Builder(MediaItem.fromUri(it.toURI().toString())).build()
    }
    val composition = Composition.Builder(EditedMediaItemSequence.Builder(items).build()).build()
    // Transformer must be started, and answers, on a thread with a Looper.
    withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { running ->
            val transformer = Transformer.Builder(this@joinVoice)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) =
                        running.resume(Unit)

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) = running.resumeWithException(
                        IOException("cannot join the voice note", exportException)
                    )
                })
                .build()
            running.invokeOnCancellation { transformer.cancel() }
            transformer.start(composition, output.path)
        }
    }
}
