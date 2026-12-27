package app.chirkut.ui.call

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.call.CallPhase
import app.chirkut.ui.theme.ChirkutTheme
import app.chirkut.ui.theme.Spacing
import app.chirkut.ui.theme.callColors

// The shade behind the header and the controls of a picture, as in the approved mock.
private const val SHADE_TOP_ALPHA = 0.6f
private const val SHADE_TOP_END = 0.24f
private const val SHADE_BOTTOM_START = 0.6f
private const val SHADE_BOTTOM_ALPHA = 0.67f

/**
 * A video call: with one other person a picture or the skin fills the screen and the other
 * picture is a small window; with more, everyone's picture has a tile of its own. The ground is
 * dark in both themes, so that the pictures stand out.
 */
@Composable
fun VideoCallScreen(party: CallParty, status: CallStatus, actions: CallActions) {
    ChirkutTheme(darkTheme = true) {
        LightStatusIcons()
        if (status.people.size > 1) {
            VideoGroupScreen(party, status, actions)
        } else {
            VideoPairScreen(party, status, actions)
        }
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
    val connected = hasConnected(status.phase)
    val stage = videoStage(status.phase, own = own != null, theirs = theirs != null)
    var swapped by rememberSaveable { mutableStateOf(false) }
    val placed = picturesOf(stage, own, theirs)
    val pictures = if (swapped) placed.swapped() else placed
    val big = pictures.big
    HidingControls(mayHide = connected && big != null) { shown ->
        PairGround(big, shaded = shown) {
            if (big == null) {
                LeaveScreenButton(actions.onLeaveScreen)
            } else {
                // The camera button stands on our own picture when that is the small one.
                val switchCamera = actions.onSwitchCamera.takeIf { big.own }
                Fading(shown) {
                    CallHeader(party, status, actions.copy(onSwitchCamera = switchCamera))
                }
            }
            if (status.weak) WeakConnectionStrip(actions.onVoiceOnly)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (big == null) CallIdentity(party, skinLine(status))
                pictures.small?.let { small ->
                    SmallPicture(
                        feed = small,
                        onSwap = { swapped = !swapped }.takeIf { big != null },
                        onSwitchCamera = actions.onSwitchCamera.takeIf { small.own && shown }
                    )
                }
            }
            Fading(shown) { CallControls(videoOn = own != null, status, actions) }
        }
    }
}

// The picture that fills the screen, or the plain ground, with the rest of the call over it.
@Composable
private fun PairGround(
    picture: VideoFeed?,
    shaded: Boolean,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().background(callColors().ground)) {
        if (picture != null) {
            VideoView(picture, Modifier.fillMaxSize(), overlay = false)
            Fading(shaded) { Box(modifier = Modifier.fillMaxSize().background(shade())) }
        }
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(Spacing.dp16),
            verticalArrangement = Arrangement.spacedBy(Spacing.dp8),
            content = content
        )
    }
}

// The skin names the person, and says their camera is off while the call is connected.
@Composable
private fun skinLine(status: CallStatus): String {
    val line = callStateLine(status)
    if (!hasConnected(status.phase) || status.phase == CallPhase.Ended) return line
    return stringResource(R.string.call_their_camera_off, line)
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

// Our own picture has a tile of its own among the others.
@Composable
private fun VideoGroupScreen(party: CallParty, status: CallStatus, actions: CallActions) {
    HidingControls(mayHide = hasConnected(status.phase)) { shown ->
        CallGround {
            Fading(shown) { CallHeader(party, status, actions) }
            if (status.weak) WeakConnectionStrip(actions.onVoiceOnly)
            VideoTiles(
                people = status.people,
                own = OwnTile(status.own, status.switches.muted),
                modifier = Modifier.weight(1f).padding(vertical = Spacing.dp8)
            )
            Fading(shown) { CallControls(status.own?.track != null, status, actions) }
        }
    }
}
