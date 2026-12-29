package app.chirkut.ui.conversation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import app.chirkut.ui.components.PhotoViewer
import java.io.File
import kotlinx.coroutines.launch

// Sharper than the screen, so an enlarged photo still shows its details.
private const val PIXELS_PER_SCREEN_PIXEL = 2

/** The photo or video of a message that a tap opened, in full. */
@Composable
fun OpenedMedia(content: MessageContent, state: ConversationState) {
    val context = LocalContext.current
    val close = { state.mediaToOpen = null }
    val share: () -> Unit = { state.scope.launch { state.shareMedia(context, content) } }
    when (content) {
        is PhotoContent -> {
            val file = rememberOpenedFile(state, content.file, content.remote)
            FilePhotoViewer(file, close, share)
        }
        is VideoContent -> {
            val file = rememberOpenedFile(state, content.file, content.remote)
            VideoViewer(file, close, share)
        }
        else -> Unit
    }
}

/** A photo kept in a [file], in full. The file is null while it is fetched. */
@Composable
fun FilePhotoViewer(file: File?, onClose: () -> Unit, onShare: () -> Unit) {
    val width = LocalWindowInfo.current.containerSize.width * PIXELS_PER_SCREEN_PIXEL
    PhotoViewer(file?.let { rememberPhoto(it, width) }, onClose, onShare)
}
