package app.chirkut.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.chirkut.R

/** The large [avatar] on a page. When it shows a [photo], a tap opens that in full. */
@Composable
fun PagePhoto(photo: ImageBitmap?, avatar: @Composable () -> Unit) {
    if (photo == null) {
        avatar()
        return
    }
    var open by rememberSaveable { mutableStateOf(false) }
    val label = stringResource(R.string.media_photo)
    Box(
        Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClickLabel = label) { open = true }
            .semantics { contentDescription = label }
    ) {
        avatar()
    }
    if (open) PhotoViewer(photo, onClose = { open = false })
}
