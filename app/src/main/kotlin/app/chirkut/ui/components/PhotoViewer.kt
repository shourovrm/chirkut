package app.chirkut.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.center
import androidx.compose.ui.unit.toOffset
import app.chirkut.R

private const val DOUBLE_TAP_ZOOM = 2.5f

/** A photo in full, which two fingers or a double tap enlarge. It is null while it loads. */
@Composable
fun PhotoViewer(photo: ImageBitmap?, onClose: () -> Unit, onShare: (() -> Unit)? = null) {
    FullScreenViewer(onClose, onShare) {
        if (photo == null) CircularProgressIndicator() else ZoomablePhoto(photo)
    }
}

@Composable
private fun ZoomablePhoto(photo: ImageBitmap) {
    var zoom by remember(photo) { mutableStateOf(Zoom()) }
    Image(
        bitmap = photo,
        contentDescription = stringResource(R.string.media_photo),
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(photo) {
                detectTapGestures(
                    onDoubleTap = { tapped ->
                        val around = tapped - size.center.toOffset()
                        val enlarged = zoom.scaledBy(DOUBLE_TAP_ZOOM, around).keptWithin(size)
                        zoom = if (zoom.scale > 1f) Zoom() else enlarged
                    }
                )
            }
            .pointerInput(photo) {
                detectTransformGestures { centroid, pan, factor, _ ->
                    val around = centroid - size.center.toOffset()
                    zoom = zoom.scaledBy(factor, around).movedBy(pan).keptWithin(size)
                }
            }
            .graphicsLayer {
                scaleX = zoom.scale
                scaleY = zoom.scale
                translationX = zoom.offset.x
                translationY = zoom.offset.y
            },
        contentScale = ContentScale.Fit
    )
}
