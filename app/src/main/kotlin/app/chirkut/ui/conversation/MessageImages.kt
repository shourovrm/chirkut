package app.chirkut.ui.conversation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import app.chirkut.media.decodePhoto
import app.chirkut.media.renderFirstPage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The photo, decoded off the main thread; null until it is ready or when it cannot be read. */
@Composable
fun rememberPhoto(file: File, widthPixels: Int): ImageBitmap? {
    val photo: State<ImageBitmap?> = produceState(null, file, widthPixels) {
        value = withContext(Dispatchers.IO) { decodePhoto(file, widthPixels)?.asImageBitmap() }
    }
    return photo.value
}

/** The first page of a PDF, drawn off the main thread; null until it is ready. */
@Composable
fun rememberPdfPage(file: File, widthPixels: Int): ImageBitmap? {
    val background = MaterialTheme.colorScheme.surfaceContainerLowest.toArgb()
    val page: State<ImageBitmap?> = produceState(null, file, widthPixels) {
        value = withContext(Dispatchers.IO) {
            renderFirstPage(file, widthPixels, background)?.asImageBitmap()
        }
    }
    return page.value
}
