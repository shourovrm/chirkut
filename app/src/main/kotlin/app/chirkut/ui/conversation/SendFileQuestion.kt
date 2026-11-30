package app.chirkut.ui.conversation

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.media.StoredAttachment
import app.chirkut.media.mimeType
import app.chirkut.media.preparePhoto
import app.chirkut.media.prepareVideo
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "SendFileQuestion"
private const val IMAGE_TYPES = "image/"
private const val VIDEO_TYPES = "video/"

/**
 * Asks whether the photo or video in fileToCheck goes out with its location details. Cleaning
 * runs in a scope that stays when the question closes, so it is not cancelled by it.
 */
@Composable
fun SendFileQuestion(state: ConversationState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val checked = state.fileToCheck ?: return
    AlertDialog(
        onDismissRequest = { state.cancelFileCheck() },
        title = { Text(stringResource(R.string.media_clean_title)) },
        text = { Text(stringResource(R.string.media_clean_text)) },
        dismissButton = {
            Row {
                TextButton(onClick = { state.sendOriginal(context, checked) }) {
                    Text(stringResource(R.string.media_send_original))
                }
                TextButton(onClick = { state.cancelFileCheck() }) {
                    Text(stringResource(R.string.conversation_cancel))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { scope.launch { state.sendCleaned(context, checked) } },
                shape = MaterialTheme.shapes.medium
            ) {
                Text(stringResource(R.string.media_clean_and_send))
            }
        }
    )
}

// The type the other app gave the file, else the one its name suggests.
fun isPhotoOrVideo(context: Context, uri: Uri, file: File): Boolean {
    val type = context.contentResolver.getType(uri) ?: mimeType(file)
    return type.startsWith(IMAGE_TYPES) || type.startsWith(VIDEO_TYPES)
}

/** Sends a copied file as it is, with whatever it says about where it came from. */
fun ConversationState.sendOriginal(context: Context, file: StoredAttachment) {
    fileToCheck = null
    deliver(OutFile(file.file, fileDetails(context, file.file.name, file.bytes)))
}

/** Forgets the file in fileToCheck and deletes its copy. */
fun ConversationState.cancelFileCheck() {
    fileToCheck?.file?.delete()
    fileToCheck = null
}

/** Removes the location details from the file in fileToCheck, then sends it as a file. */
suspend fun ConversationState.sendCleaned(context: Context, checked: StoredAttachment) {
    fileToCheck = null
    val isVideo = mimeType(checked.file).startsWith(VIDEO_TYPES)
    preparingVideo = isVideo
    try {
        val cleaned = withContext(Dispatchers.IO) { cleanedCopy(context, checked.file, isVideo) }
        sendOriginal(context, cleaned)
    } catch (e: IOException) {
        Log.w(TAG, "cannot clean ${checked.file}", e)
        checked.file.delete()
        notice = R.string.media_add_failed
    } finally {
        preparingVideo = false
    }
}

// A photo is cleaned like any photo; a video is made ready like any video.
private suspend fun ConversationState.cleanedCopy(
    context: Context,
    file: File,
    isVideo: Boolean
): StoredAttachment {
    if (!isVideo) return preparePhoto(context, file)
    val video = prepareVideo(context, Uri.fromFile(file))
    file.delete()
    keptMinutes = video.keptMinutes
    return StoredAttachment(video.file, video.file.length())
}
