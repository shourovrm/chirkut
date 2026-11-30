package app.chirkut.ui.conversation

import android.content.Context
import android.net.Uri
import android.text.format.Formatter
import android.util.Log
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

/**
 * Copies a picked file into the app and sends it. A photo or video waits in fileToCheck
 * instead, because the person decides whether its location details go with it.
 */
suspend fun ConversationState.addFile(context: Context, uri: Uri) {
    val stored = copyOrNotify(context, uri) ?: return
    if (isPhotoOrVideo(context, uri, stored.file)) {
        fileToCheck = stored
    } else {
        sendOriginal(context, stored)
    }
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

private suspend fun ConversationState.copyOrNotify(context: Context, uri: Uri): StoredAttachment? =
    try {
        withContext(Dispatchers.IO) { copyIntoApp(context, uri) }
    } catch (e: IOException) {
        notCopied(uri, e)
    } catch (e: SecurityException) {
        // The app that shared the file did not let us read it, or its permission ran out.
        notCopied(uri, e)
    }

private fun ConversationState.notCopied(uri: Uri, cause: Exception): StoredAttachment? {
    Log.w(TAG, "cannot copy $uri", cause)
    notice = R.string.media_add_failed
    return null
}

/** A file's type and size as shown under its name, for example PDF, 240 KB. */
fun fileDetails(context: Context, name: String, bytes: Long): String {
    val size = Formatter.formatShortFileSize(context, bytes)
    val type = name.substringAfterLast('.', "").uppercase()
    if (type.isEmpty()) return size
    return context.getString(R.string.media_file_details, type, size)
}
