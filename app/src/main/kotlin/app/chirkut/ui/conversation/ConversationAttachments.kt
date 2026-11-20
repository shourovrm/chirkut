package app.chirkut.ui.conversation

import android.content.Context
import android.net.Uri
import android.text.format.Formatter
import android.util.Log
import app.chirkut.R
import app.chirkut.media.RecordedVoice
import app.chirkut.media.StoredAttachment
import app.chirkut.media.copyIntoApp
import app.chirkut.media.formatDuration
import app.chirkut.media.saveCopy
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// What sending an attachment does to a conversation. Each failure ends in a notice.

private const val TAG = "Attachments"

/** Puts a picked photo in the composer, where the person adds a caption and sends it. */
suspend fun ConversationState.addPhoto(context: Context, uri: Uri) {
    draftPhoto = copyOrNotify(context, uri) ?: return
}

/** Copies a picked file into the app and sends it. */
suspend fun ConversationState.addFile(context: Context, uri: Uri) {
    val stored = copyOrNotify(context, uri) ?: return
    append(FileContent(stored.file.name, fileDetails(context, stored), stored.file))
}

fun ConversationState.sendPhoto(caption: String) {
    val photo = draftPhoto ?: return
    append(PhotoContent(caption.ifBlank { null }, photo.file))
    draftPhoto = null
}

fun ConversationState.sendVoice(voice: RecordedVoice) {
    append(VoiceContent(formatDuration(voice.seconds), voice.bars, voice.file))
}

suspend fun ConversationState.saveFile(context: Context, file: File, destination: Uri) {
    try {
        withContext(Dispatchers.IO) { saveCopy(context, file, destination) }
    } catch (e: IOException) {
        Log.w(TAG, "cannot save $file", e)
        notice = R.string.media_save_failed
    }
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

private fun fileDetails(context: Context, stored: StoredAttachment): String {
    val size = Formatter.formatShortFileSize(context, stored.bytes)
    val type = stored.file.extension.uppercase()
    if (type.isEmpty()) return size
    return context.getString(R.string.media_file_details, type, size)
}
