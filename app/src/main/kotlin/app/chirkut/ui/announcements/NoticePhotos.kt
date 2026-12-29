package app.chirkut.ui.announcements

import android.content.Context
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.media.copyIntoApp
import app.chirkut.media.openOrNull
import app.chirkut.media.preparePhoto
import app.chirkut.media.shareFile
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.SealedFile
import app.chirkut.ui.conversation.FilePhotoViewer
import app.chirkut.ui.conversation.ImageBlock
import app.chirkut.ui.conversation.rememberPhoto
import app.chirkut.ui.theme.ConversationSizes
import app.chirkut.ui.theme.MediaSizes
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "NoticePhotos"

/** Opens the phone's photo picker. The picked photos come back as copies that are ready to send. */
@Composable
fun rememberPhotoPicker(onPicked: (List<File>) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(NoticeDraft.MAX_PHOTOS)
    ) { uris -> scope.launch { onPicked(uris.mapNotNull { copyPhoto(context, it) }) } }
    return { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
}

// Null when the photo cannot be read, which the person is told.
private suspend fun copyPhoto(context: Context, uri: Uri): File? = try {
    withContext(Dispatchers.IO) { preparePhoto(context, copyIntoApp(context, uri).file).file }
} catch (e: IOException) {
    Log.w(TAG, "cannot prepare $uri", e)
    Toast.makeText(context, R.string.media_add_failed, Toast.LENGTH_SHORT).show()
    null
}

/** One photo of a posted notice, fetched the first time. A tap opens it in full. */
@Composable
fun NoticePhoto(photo: SealedFile) {
    val context = LocalContext.current
    val vault = ChatServices.current?.vault
    val file by produceState<File?>(initialValue = null, photo, vault) {
        value = vault?.openOrNull(photo)
    }
    var open by rememberSaveable { mutableStateOf(false) }
    BoxWithConstraints {
        val image = file?.let { rememberPhoto(it, constraints.maxWidth) }
        if (image == null) {
            ImageBlock(R.drawable.ic_image, ConversationSizes.photoHeight)
            return@BoxWithConstraints
        }
        Image(
            bitmap = image,
            contentDescription = stringResource(R.string.media_photo),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = MediaSizes.photoMaxHeight)
                .clip(MaterialTheme.shapes.small)
                .clickable { open = true },
            contentScale = ContentScale.FillWidth
        )
    }
    if (open) {
        FilePhotoViewer(
            file,
            onClose = { open = false },
            onShare = { file?.let { shareFile(context, it) } }
        )
    }
}
