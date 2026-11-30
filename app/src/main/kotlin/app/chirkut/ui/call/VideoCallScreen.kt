package app.chirkut.ui.call

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.call.CallPhase
import app.chirkut.ui.theme.ChirkutTheme
import app.chirkut.ui.theme.Spacing
import app.chirkut.ui.theme.StartCallsSizes
import app.chirkut.ui.theme.callColors

// From this many others on, our own picture takes a place in the grid instead of the corner.
private const val GRID_FROM = 3

// The shade behind the header and the controls of a picture, as in the approved mock.
private const val SHADE_TOP_ALPHA = 0.6f
private const val SHADE_TOP_END = 0.24f
private const val SHADE_BOTTOM_START = 0.72f
private const val SHADE_BOTTOM_ALPHA = 0.67f

/**
 * A video call: with one other person a picture or the skin fills the screen and the other
 * picture is a small window; with more, everyone's picture has a tile of its own.
 */
@Composable
fun VideoCallScreen(party: CallParty, status: CallStatus, actions: CallActions) {
    if (status.people.size > 1) {
        VideoGroupScreen(party, status, actions)
    } else {
        VideoPairScreen(party, status, actions)
    }
}

/** The pictures of a call with one other person: the big one, if any, and the small one. */
private class Pictures(val big: VideoFeed?, val small: VideoFeed?) {
    // There is nothing to swap until both pictures exist.
    fun swapped() = if (big != null && small != null) Pictures(small, big) else this
}

private fun picturesOf(stage: VideoStage, own: VideoFeed?, theirs: VideoFeed?) = when (stage) {
    VideoStage.OwnPicture -> Pictures(big = own, small = null)
    VideoStage.Skin -> Pictures(big = null, small = own)
    VideoStage.TheirPicture -> Pictures(big = theirs, small = own)
}

@Composable
private fun VideoPairScreen(party: CallParty, status: CallStatus, actions: CallActions) {
    val own = status.own?.takeIf { it.track != null }
    val theirs = status.people.firstOrNull()?.feed?.takeIf { it.track != null }
    val stage = videoStage(status.phase, own = own != null, theirs = theirs != null)
    var swapped by rememberSaveable { mutableStateOf(false) }
    val placed = picturesOf(stage, own, theirs)
    val pictures = if (swapped) placed.swapped() else placed
    val big = pictures.big
    val small = pictures.small
    Box(modifier = Modifier.fillMaxSize()) {
        if (big != null) {
            PictureGround(big) { PictureCall(party, status, actions) }
        } else {
            SkinScreen(party, status, actions)
        }
        if (small != null) {
            SmallPicture(small, onSwap = { swapped = !swapped }.takeIf { big != null })
        }
    }
}

// A picture fills the screen, so the text and controls stay light in both themes.
@Composable
private fun PictureGround(picture: VideoFeed, content: @Composable ColumnScope.() -> Unit) {
    ChirkutTheme(darkTheme = true) {
        Box(modifier = Modifier.fillMaxSize().background(callColors().ground)) {
            VideoView(picture, Modifier.fillMaxSize(), overlay = false)
            Box(modifier = Modifier.fillMaxSize().background(shade()))
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(Spacing.dp16),
                content = content
            )
        }
    }
}

@Composable
private fun ColumnScope.PictureCall(party: CallParty, status: CallStatus, actions: CallActions) {
    val ownCamera = status.own?.track != null
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)) {
        CallTitle(party, status, Modifier.weight(1f))
        if (ownCamera) SwitchCameraButton(actions.onSwitchCamera)
    }
    Spacer(Modifier.weight(1f))
    CallControls(videoOn = ownCamera, status = status, actions = actions)
}

// The skin names the person, and says their camera is off while the call is connected.
@Composable
private fun SkinScreen(party: CallParty, status: CallStatus, actions: CallActions) {
    val line = callStateLine(status)
    val stateLine = if (hasConnected(status.phase) && status.phase != CallPhase.Ended) {
        stringResource(R.string.call_their_camera_off, line)
    } else {
        line
    }
    CallGround {
        CallIdentity(party, stateLine)
        Spacer(Modifier.weight(1f))
        CallControls(videoOn = status.own?.track != null, status = status, actions = actions)
    }
}

@Composable
private fun shade(): Brush {
    val scrim = MaterialTheme.colorScheme.scrim
    val clear = scrim.copy(alpha = 0f)
    return Brush.verticalGradient(
        0f to scrim.copy(alpha = SHADE_TOP_ALPHA),
        SHADE_TOP_END to clear,
        SHADE_BOTTOM_START to clear,
        1f to scrim.copy(alpha = SHADE_BOTTOM_ALPHA)
    )
}

@Composable
private fun VideoGroupScreen(party: CallParty, status: CallStatus, actions: CallActions) {
    val grid = status.people.size >= GRID_FROM
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(Spacing.dp16)
        ) {
            VideoHeader(party, status, actions)
            VideoTiles(
                people = status.people,
                own = status.own?.takeIf { grid },
                modifier = Modifier.weight(1f).padding(vertical = Spacing.dp8)
            )
            val ownCamera = status.own?.track != null
            CallControls(videoOn = ownCamera, status = status, actions = actions)
        }
    }
}

@Composable
private fun VideoHeader(party: CallParty, status: CallStatus, actions: CallActions) {
    // Our own picture shows in the corner while our camera sends one, unless it has a tile.
    val corner = status.own?.takeIf { it.track != null && status.people.size < GRID_FROM }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)) {
        CallTitle(party, status, Modifier.weight(1f))
        SwitchCameraButton(actions.onSwitchCamera)
        if (corner != null) {
            Box(
                modifier = Modifier
                    .size(StartCallsSizes.selfViewWidth, StartCallsSizes.selfViewHeight)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            ) {
                VideoView(corner, Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun CallTitle(party: CallParty, status: CallStatus, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(
            text = party.name,
            style = MaterialTheme.typography.titleLarge,
            color = callColors().content
        )
        Text(
            text = callStateLine(status),
            style = MaterialTheme.typography.bodyLarge,
            color = callColors().contentVariant
        )
    }
}

@Composable
private fun SwitchCameraButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.ic_cameraswitch),
            contentDescription = stringResource(R.string.call_switch_camera),
            tint = callColors().content
        )
    }
}
