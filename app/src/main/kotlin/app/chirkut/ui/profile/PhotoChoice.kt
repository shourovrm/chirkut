package app.chirkut.ui.profile

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import app.chirkut.R
import app.chirkut.ui.components.Avatar
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val OWN_PHOTO_FILE = "own_profile_photo.jpg"
const val COMMUNITY_PHOTO_FILE = "community_photo.jpg"

/** A stored picture, if any, and the action that lets the person choose another. */
class PhotoChoice(val image: ImageBitmap?, val choose: () -> Unit)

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
    return PhotoChoice(image) { picker.launch(imageOnly) }
}

/** The chosen picture, or the initials block while there is none. */
@Composable
fun PhotoAvatar(photo: ImageBitmap?, initials: String, size: Dp) {
    if (photo == null) {
        Avatar(initials, colorIndex = 0, size = size)
        return
    }
    Image(
        bitmap = photo,
        contentDescription = null,
        modifier = Modifier.size(size).clip(MaterialTheme.shapes.medium),
        contentScale = ContentScale.Crop
    )
}
