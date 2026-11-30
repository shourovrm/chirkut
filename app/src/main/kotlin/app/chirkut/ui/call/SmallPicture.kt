package app.chirkut.ui.call

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.chirkut.R
import app.chirkut.ui.theme.Spacing
import app.chirkut.ui.theme.StartCallsSizes
import kotlin.math.roundToInt

/**
 * One picture of a call as a small window that can be dragged anywhere inside the safe area.
 * It starts at the top right, below the header. A tap calls [onSwap]; without it a tap does
 * nothing. A drag is not a tap.
 */
@Composable
fun SmallPicture(feed: VideoFeed, onSwap: (() -> Unit)?) {
    // Kept as a distance from the starting corner, so that a rotation keeps the corner.
    var shiftX by rememberSaveable { mutableIntStateOf(0) }
    var shiftY by rememberSaveable { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val width = with(density) { StartCallsSizes.selfViewWidth.roundToPx() }
    val height = with(density) { StartCallsSizes.selfViewHeight.roundToPx() }
    val size = IntSize(width, height)
    val top = with(density) { Spacing.dp64.roundToPx() }
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().padding(Spacing.dp16)) {
        val screen = IntSize(constraints.maxWidth, constraints.maxHeight)
        val corner = IntOffset(screen.width - size.width, top)
        val place = keepInside(corner + IntOffset(shiftX, shiftY), size, screen)
        val moveBy = rememberUpdatedState { amount: Offset ->
            val moved = place + IntOffset(amount.x.roundToInt(), amount.y.roundToInt()) - corner
            shiftX = moved.x
            shiftY = moved.y
        }
        PictureWindow(feed, place, onDrag = { moveBy.value(it) }, onSwap = onSwap)
    }
}

// The offset is applied in the layout phase: a surface cannot be moved by a graphics layer.
@Composable
private fun PictureWindow(
    feed: VideoFeed,
    place: IntOffset,
    onDrag: (Offset) -> Unit,
    onSwap: (() -> Unit)?
) {
    val description = stringResource(
        if (feed.own) R.string.call_own_picture else R.string.call_their_picture
    )
    Box(
        modifier = Modifier
            .offset { place }
            .size(StartCallsSizes.selfViewWidth, StartCallsSizes.selfViewHeight)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .semantics { contentDescription = description }
            .pointerInput(Unit) {
                detectDragGestures { change, amount ->
                    change.consume()
                    onDrag(amount)
                }
            }
            .clickable(
                enabled = onSwap != null,
                onClickLabel = stringResource(R.string.call_swap_pictures),
                role = Role.Button,
                onClick = onSwap ?: {}
            )
    ) {
        VideoView(feed, Modifier.fillMaxSize(), overlay = true)
    }
}
