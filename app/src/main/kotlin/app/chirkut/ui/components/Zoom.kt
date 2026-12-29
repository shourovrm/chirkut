package app.chirkut.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize

private const val MAX_SCALE = 5f

/** How much a photo is enlarged, and how far its centre is moved from that of the screen. */
data class Zoom(val scale: Float = 1f, val offset: Offset = Offset.Zero) {
    /** The point [around], measured from the centre of the screen, stays where it is. */
    fun scaledBy(factor: Float, around: Offset): Zoom {
        val newScale = (scale * factor).coerceIn(1f, MAX_SCALE)
        return Zoom(newScale, around - (around - offset) * (newScale / scale))
    }

    fun movedBy(pan: Offset): Zoom = copy(offset = offset + pan)

    /** Stops the photo from being moved off a screen of [size]. */
    fun keptWithin(size: IntSize): Zoom {
        val limitX = size.width * (scale - 1f) / 2f
        val limitY = size.height * (scale - 1f) / 2f
        val kept = Offset(offset.x.coerceIn(-limitX, limitX), offset.y.coerceIn(-limitY, limitY))
        return copy(offset = kept)
    }
}
