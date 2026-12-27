package app.chirkut.ui.conversation

import android.content.Context
import android.util.Log
import app.chirkut.R
import app.chirkut.media.saveToGallery
import app.chirkut.media.shareFile
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "SelectedMedia"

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

/** Hands the photo or video of a message to another app. */
suspend fun ConversationState.shareMedia(context: Context, content: MessageContent) {
    try {
        val file = openedFile(content) ?: throw IOException("the file is not on this phone")
        if (!shareFile(context, file)) notice = R.string.media_no_app
    } catch (e: IOException) {
        Log.w(TAG, "cannot share", e)
        notice = R.string.media_share_failed
    }
}

// The file of a photo or video on this phone, fetched first when it was received.
private suspend fun ConversationState.openedFile(content: MessageContent): File? = when (content) {
    is PhotoContent -> content.file ?: content.remote?.let { link?.open(it) }
    is VideoContent -> content.file ?: content.remote?.let { link?.open(it) }
    else -> null
}
