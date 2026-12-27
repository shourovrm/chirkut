package app.chirkut.ui.call

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.round
import app.chirkut.R
import app.chirkut.ui.theme.StartCallsSizes
import app.chirkut.ui.theme.callColors
import kotlin.math.roundToInt

private const val BUTTON_SCRIM_ALPHA = 0.5f

/**
 * One picture of a call as a small window that can be dragged anywhere inside its place. A tap
 * calls [onSwap], and the window starts at the bottom right. Without [onSwap] there is no other
 * picture: the window starts at the top right, clear of the person's name. A drag is not a tap.
 * With [onSwitchCamera] the window carries the button for it.
 */
@Composable
fun SmallPicture(feed: VideoFeed, onSwap: (() -> Unit)?, onSwitchCamera: (() -> Unit)?) {
    // Kept as a share of the free space, so that a picture at an edge stays there when the
    // space changes: on a rotation, and as the buttons come and go.
    var across by rememberSaveable { mutableFloatStateOf(1f) }
    val startDown = if (onSwap == null) 0f else 1f
    var down by rememberSaveable(startDown) { mutableFloatStateOf(startDown) }
    val density = LocalDensity.current
    val width = with(density) { StartCallsSizes.selfViewWidth.roundToPx() }
    val height = with(density) { StartCallsSizes.selfViewHeight.roundToPx() }
    val size = IntSize(width, height)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screen = IntSize(constraints.maxWidth, constraints.maxHeight)
        val farthest = keepInside(IntOffset(screen.width, screen.height), size, screen)
        val place = IntOffset((across * farthest.x).roundToInt(), (down * farthest.y).roundToInt())
        val moveBy = rememberUpdatedState { amount: Offset ->
            val moved = keepInside(place + amount.round(), size, screen)
            if (farthest.x > 0) across = moved.x.toFloat() / farthest.x
            if (farthest.y > 0) down = moved.y.toFloat() / farthest.y
        }
        // The offset is applied in the layout phase: a graphics layer cannot move a surface.
        val dragged = Modifier
            .offset { place }
            .pointerInput(Unit) {
                detectDragGestures { change, amount ->
                    change.consume()
                    moveBy.value(amount)
                }
            }
        Box(modifier = dragged) {
            PictureWindow(feed, onSwap)
            if (onSwitchCamera != null) {
                Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                    CameraButton(onSwitchCamera)
                }
            }
        }
    }
}

@Composable
private fun CameraButton(onClick: () -> Unit) {
    FilledIconButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.scrim.copy(alpha = BUTTON_SCRIM_ALPHA),
            contentColor = callColors().content
        )
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_cameraswitch),
            contentDescription = stringResource(R.string.call_switch_camera)
        )
    }
}

@Composable
private fun PictureWindow(feed: VideoFeed, onSwap: (() -> Unit)?) {
    val description = stringResource(
        if (feed.own) R.string.call_own_picture else R.string.call_their_picture
    )
    Box(
        modifier = Modifier
            .size(StartCallsSizes.selfViewWidth, StartCallsSizes.selfViewHeight)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .semantics { contentDescription = description }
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
