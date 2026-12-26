package app.chirkut.ui.call

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.chirkut.call.CallEngine
import app.chirkut.call.CallPhase
import app.chirkut.call.SignalMessage
import app.chirkut.call.personToName

// With two people connected, leaving ends the call for both, so there is nothing to choose.
private const val MOST_WITHOUT_CHOICE = 2

/**
 * The screen of a call run by [engine]: Incoming call while it rings for the person, then
 * the Call or Video call screen. [startedHere] is true when this person started the call.
 */
@Composable
fun LiveCallScreen(party: CallParty, engine: CallEngine, startedHere: Boolean) {
    val state by engine.state.collectAsState()
    if (engine.isIncoming && state.phase == CallPhase.Ringing) {
        val actions = IncomingActions(onDecline = { engine.hangUp() }, onAnswer = engine::answer)
        IncomingCallScreen(party, incomingLine(state.video), actions)
    } else {
        RunningCallScreen(party, engine, startedHere)
    }
}

@Composable
private fun RunningCallScreen(party: CallParty, engine: CallEngine, startedHere: Boolean) {
    val state by engine.state.collectAsState()
    val ownTrack by engine.localVideo.collectAsState()
    val fromFrontCamera by engine.fromFrontCamera.collectAsState()
    val own = VideoFeed(ownTrack, engine.eglContext, own = true, mirrored = fromFrontCamera)
    val status = state.toStatus(engine.lowData, own)
    val mayEndForEveryone = startedHere && state.connectedCount > MOST_WITHOUT_CHOICE
    var adding by remember { mutableStateOf(false) }
    val actions = CallActions(
        onEnd = { engine.hangUp() },
        onVideo = rememberVideoToggle(engine, ownCamera = ownTrack != null),
        onSwitchCamera = engine::switchCamera,
        onMute = engine::setMuted,
        onSpeaker = engine::setSpeaker,
        onAdd = { adding = true },
        onEndForEveryone = { engine.hangUp(SignalMessage.EndForEveryone) }
            .takeIf { mayEndForEveryone }
    )
    if (rememberCallWindow(state.video)) {
        // Only the others' pictures fit, and the small window takes no taps on controls.
        val ground = MaterialTheme.colorScheme.surfaceContainerHigh
        VideoTiles(status.people, own = null, Modifier.fillMaxSize().background(ground))
        return
    }
    val named = personToName(state.others, party.memberKey)?.toParty() ?: party
    if (state.video) VideoCallScreen(named, status, actions) else CallScreen(named, status, actions)
    if (adding) {
        AddToCallSheet(inCall = state.others.map { it.key }) { adding = false }
    }
}

// The Video control starts our picture, which needs the camera, or stops it. It follows our
// own camera, not whether the other person sends a picture.
@Composable
private fun rememberVideoToggle(engine: CallEngine, ownCamera: Boolean): () -> Unit {
    val askPermissions = rememberCallPermissions { granted ->
        if (granted.camera) engine.addVideo()
    }
    if (ownCamera) return engine::stopVideo
    return { askPermissions(true) }
}
