package app.chirkut.media

import android.content.Context
import android.media.MediaCodecInfo
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.AudioEncoderSettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * Re-encodes [source] into [output] as [plan] says: H.264 and AAC at the plan's fixed
 * bitrate, scaled to the plan's height, clipped by time when the plan cuts. Throws
 * IOException when the video cannot be encoded.
 */
@androidx.annotation.OptIn(UnstableApi::class)
suspend fun Context.transcodeVideo(source: Uri, output: File, plan: VideoPlan) {
    // Transformer must be started, and answers, on a thread with a Looper.
    withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { running ->
            val transformer = transformerFor(this@transcodeVideo, plan.size, running)
            running.invokeOnCancellation { transformer.cancel() }
            transformer.start(editedItem(source, plan), output.path)
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
private fun transformerFor(
    context: Context,
    size: VideoSize,
    running: CancellableContinuation<Unit>
): Transformer {
    val video = VideoEncoderSettings.Builder()
        .setBitrate(size.videoBitrate)
        .setBitrateMode(MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR)
        .build()
    val audio = AudioEncoderSettings.Builder().setBitrate(AUDIO_BITRATE).build()
    val encoders = DefaultEncoderFactory.Builder(context)
        .setRequestedVideoEncoderSettings(video)
        .setRequestedAudioEncoderSettings(audio)
        .build()
    return Transformer.Builder(context)
        .setVideoMimeType(MimeTypes.VIDEO_H264)
        .setAudioMimeType(MimeTypes.AUDIO_AAC)
        .setEncoderFactory(encoders)
        .addListener(object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) =
                running.resume(Unit)

            override fun onError(
                composition: Composition,
                exportResult: ExportResult,
                exportException: ExportException
            ) = running.resumeWithException(IOException("cannot encode the video", exportException))
        })
        .build()
}

@androidx.annotation.OptIn(UnstableApi::class)
private fun editedItem(source: Uri, plan: VideoPlan): EditedMediaItem {
    val item = MediaItem.Builder().setUri(source)
    if (plan.cut) {
        val clip = MediaItem.ClippingConfiguration.Builder().setEndPositionMs(plan.keptMillis)
        item.setClippingConfiguration(clip.build())
    }
    val effects = Effects(emptyList(), listOf(Presentation.createForHeight(plan.size.height)))
    return EditedMediaItem.Builder(item.build()).setEffects(effects).build()
}
