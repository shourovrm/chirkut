package app.chirkut.ui.call

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.chirkut.call.CallPhase

/** What fills the screen of a video call with one other person. */
enum class VideoStage { OwnPicture, Skin, TheirPicture }

/** Whether the call has connected; a connection that is coming back still counts. */
fun hasConnected(phase: CallPhase) = when (phase) {
    CallPhase.Calling, CallPhase.Ringing, CallPhase.Connecting -> false
    else -> true
}

/**
 * Our own picture fills the screen until the call connects, theirs once it has. Without a
 * picture to show, the Chirkut skin stands in. [own] and [theirs] say whether each has a picture.
 */
fun videoStage(phase: CallPhase, own: Boolean, theirs: Boolean): VideoStage = when {
    !hasConnected(phase) && own -> VideoStage.OwnPicture
    hasConnected(phase) && theirs -> VideoStage.TheirPicture
    else -> VideoStage.Skin
}

/** Moves [place] the least that puts a picture of [size] inside [screen]. */
fun keepInside(place: IntOffset, size: IntSize, screen: IntSize): IntOffset {
    val farthestX = (screen.width - size.width).coerceAtLeast(0)
    val farthestY = (screen.height - size.height).coerceAtLeast(0)
    return IntOffset(place.x.coerceIn(0, farthestX), place.y.coerceIn(0, farthestY))
}
