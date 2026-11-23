package app.chirkut.ui.conversation

import android.content.Context
import android.net.Uri
import android.text.format.Formatter
import android.util.Log
import androidx.core.content.FileProvider
import app.chirkut.R
import app.chirkut.media.RecordedVoice
import app.chirkut.media.StoredAttachment
import app.chirkut.media.copyIntoApp
import app.chirkut.media.preparePhoto
import app.chirkut.media.prepareVideo
import app.chirkut.media.saveCopy
import app.chirkut.media.saveToGallery
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// What sending an attachment does to a conversation. Each failure ends in a notice.

private const val TAG = "Attachments"

/** Puts a picked photo in the composer, where the person adds a caption and sends it. */
suspend fun ConversationState.addPhoto(context: Context, uri: Uri) {
    val copied = copyOrNotify(context, uri) ?: return
    draftPhoto = try {
        withContext(Dispatchers.IO) { preparePhoto(context, copied.file) }
    } catch (e: IOException) {
        Log.w(TAG, "cannot prepare $uri", e)
        notice = R.string.media_add_failed
        return
    }
}

/** An empty file in the cache where the camera writes a photo or video. */
fun newCaptureFile(context: Context, extension: String): File {
    val folder = File(context.cacheDir, "captures").apply { mkdirs() }
    return File.createTempFile("capture", extension, folder)
}

/** Puts a photo the camera took in the composer, then removes the camera's file. */
suspend fun ConversationState.addCapturedPhoto(context: Context, capture: File) {
    try {
        addPhoto(context, captureUri(context, capture))
    } finally {
        capture.delete()
    }
}

/** Sends a video the camera recorded, then removes the camera's file. */
suspend fun ConversationState.addCapturedVideo(context: Context, capture: File) {
    try {
        addVideo(context, captureUri(context, capture))
    } finally {
        capture.delete()
    }
}

// The authority is the one the manifest gives the FileProvider: the application id and ".files".
fun captureUri(context: Context, capture: File): Uri =
    FileProvider.getUriForFile(context, context.packageName + ".files", capture)

/** Copies a picked file into the app and sends it. */
suspend fun ConversationState.addFile(context: Context, uri: Uri) {
    val stored = copyOrNotify(context, uri) ?: return
    deliver(OutFile(stored.file, fileDetails(context, stored.file.name, stored.bytes)))
}

/** Makes a picked video ready, then sends it. A long video is cut, and the sender is told. */
suspend fun ConversationState.addVideo(context: Context, uri: Uri) {
    preparingVideo = true
    try {
        val video = withContext(Dispatchers.IO) { prepareVideo(context, uri) }
        keptMinutes = video.keptMinutes
        deliver(OutVideo(video.file, video.seconds))
    } catch (e: IOException) {
        Log.w(TAG, "cannot prepare $uri", e)
        notice = R.string.media_add_failed
    } finally {
        preparingVideo = false
    }
}

fun ConversationState.sendPhoto(caption: String) {
    val photo = draftPhoto ?: return
    deliver(OutPhoto(photo.file, caption.ifBlank { null }))
    draftPhoto = null
}

fun ConversationState.sendVoice(voice: RecordedVoice) = deliver(OutVoice(voice))

suspend fun ConversationState.saveFile(context: Context, file: File, destination: Uri) {
    try {
        withContext(Dispatchers.IO) { saveCopy(context, file, destination) }
    } catch (e: IOException) {
        Log.w(TAG, "cannot save $file", e)
        notice = R.string.media_save_failed
    }
}

/** Copies the selected photos and videos to the gallery and says so. */
suspend fun ConversationState.saveSelectedToGallery(context: Context) {
    val media = selectedMedia()
    clearSelection()
    try {
        for (content in media) {
            val file = openedFile(content) ?: throw IOException("a file is not on this phone")
            withContext(Dispatchers.IO) { saveToGallery(context, file) }
        }
        notice = R.string.media_saved
    } catch (e: IOException) {
        Log.w(TAG, "cannot save to the gallery", e)
        notice = R.string.media_save_failed
    }
}

// The file of a photo or video on this phone, fetched first when it was received.
private suspend fun ConversationState.openedFile(content: MessageContent): File? = when (content) {
    is PhotoContent -> content.file ?: content.remote?.let { link?.open(it) }
    is VideoContent -> content.file ?: content.remote?.let { link?.open(it) }
    else -> null
}

private suspend fun ConversationState.copyOrNotify(context: Context, uri: Uri): StoredAttachment? {
    try {
        return withContext(Dispatchers.IO) { copyIntoApp(context, uri) }
    } catch (e: IOException) {
        Log.w(TAG, "cannot copy $uri", e)
        notice = R.string.media_add_failed
        return null
    }
}

/** A file's type and size as shown under its name, for example PDF, 240 KB. */
fun fileDetails(context: Context, name: String, bytes: Long): String {
    val size = Formatter.formatShortFileSize(context, bytes)
    val type = name.substringAfterLast('.', "").uppercase()
    if (type.isEmpty()) return size
    return context.getString(R.string.media_file_details, type, size)
}
