package app.chirkut.ui.profile

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import app.chirkut.R
import app.chirkut.messaging.toHex
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.components.AvatarPhoto
import app.chirkut.ui.conversation.colorIndexOf
import app.chirkut.ui.start.rememberCommunity
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val OWN_PHOTO_FILE = "own_profile_photo.jpg"
const val COMMUNITY_PHOTO_FILE = "community_photo.jpg"

/** A stored picture, if any, and the actions that choose another or remove it. */
class PhotoChoice(val image: ImageBitmap?, val choose: () -> Unit, val remove: () -> Unit)

/**
 * Loads the picture stored under [fileName] and returns the action that opens the system
 * photo picker. A chosen picture is copied into the app's files and shown at once.
 */
@Composable
fun rememberPhotoChoice(fileName: String = OWN_PHOTO_FILE): PhotoChoice {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val file = remember(fileName) { File(context.filesDir, fileName) }
    var image by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(file) {
        image = withContext(Dispatchers.IO) { loadPhoto(file)?.asImageBitmap() }
    }
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val stored = withContext(Dispatchers.IO) { storePhoto(context, uri, file) }
                if (stored == null) {
                    Toast.makeText(context, R.string.phone_photo_failed, Toast.LENGTH_LONG).show()
                } else {
                    image = stored.asImageBitmap()
                }
            }
        }
    }
    val imageOnly = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    val remove = {
        file.delete()
        image = null
    }
    return PhotoChoice(image, { picker.launch(imageOnly) }, remove)
}

/** This member's own photo, or the block with their initial in the colour others see. */
@Composable
fun OwnAvatar(size: Dp) {
    val photo = rememberOwnPhoto()
    val community by rememberCommunity()
    if (photo == null) {
        val color = colorIndexOf(community?.keys?.publicKey?.toHex().orEmpty())
        Avatar(rememberOwnName().take(1).uppercase(), color, size)
    } else {
        AvatarPhoto(photo, size)
    }
}

/** The chosen picture, or the initials block while there is none. */
@Composable
fun PhotoAvatar(photo: ImageBitmap?, initials: String, size: Dp) {
    if (photo == null) {
        Avatar(initials, colorIndex = 0, size = size)
    } else {
        AvatarPhoto(photo, size)
    }
}

/** This member's own photo, or null while it loads or when none was set. */
@Composable
fun rememberOwnPhoto(): ImageBitmap? {
    val context = LocalContext.current
    return produceState<ImageBitmap?>(initialValue = null) {
        val file = File(context.filesDir, OWN_PHOTO_FILE)
        value = withContext(Dispatchers.IO) { loadPhoto(file)?.asImageBitmap() }
    }.value
}
