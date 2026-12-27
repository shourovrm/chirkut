package app.chirkut.ui.call

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.chirkut.call.CallEngine
import app.chirkut.call.CallPhase
import app.chirkut.call.CurrentCall
import app.chirkut.call.SignalMessage
import app.chirkut.call.personToName
import app.chirkut.ui.theme.ChirkutTheme
import app.chirkut.ui.theme.callColors

// With two people connected, leaving ends the call for both, so there is nothing to choose.
private const val MOST_WITHOUT_CHOICE = 2

/**
 * The screen of [call]: Incoming call while it rings for the person, then the Call or Video
 * call screen. [onLeaveScreen] goes back to the chats while the call goes on.
 */
@Composable
fun LiveCallScreen(call: CurrentCall.InCall, onLeaveScreen: () -> Unit) {
    val engine = call.engine
    val state by engine.state.collectAsState()
    if (engine.isIncoming && state.phase == CallPhase.Ringing) {
        val actions = IncomingActions(onDecline = { engine.hangUp() }, onAnswer = engine::answer)
        IncomingCallScreen(call.party.toParty(), incomingLine(state.video), actions)
    } else {
        RunningCallScreen(call, onLeaveScreen)
    }
}

@Composable
private fun RunningCallScreen(call: CurrentCall.InCall, onLeaveScreen: () -> Unit) {
    val engine = call.engine
    val state by engine.state.collectAsState()
    val ownTrack by engine.pictures.own.collectAsState()
    val fromFrontCamera by engine.pictures.fromFrontCamera.collectAsState()
    val own = VideoFeed(ownTrack, engine.eglContext, own = true, mirrored = fromFrontCamera)
    val status = state.toStatus(engine.lowData, own)
    val mayEndForEveryone = call.startedHere && state.connectedCount > MOST_WITHOUT_CHOICE
    var adding by remember { mutableStateOf(false) }
    val actions = CallActions(
        onEnd = { engine.hangUp() },
        onVideo = rememberVideoToggle(engine, ownCamera = ownTrack != null),
        onLeaveScreen = onLeaveScreen,
        onSwitchCamera = engine.pictures::switchCamera.takeIf { ownTrack != null },
        onMute = engine::setMuted,
        onSound = engine::pickSound,
        onVoiceOnly = engine.pictures::voiceOnly,
        onAdd = { adding = true },
        onEndForEveryone = { engine.hangUp(SignalMessage.EndForEveryone) }
            .takeIf { mayEndForEveryone }
    )
    if (rememberCallWindow(state.video)) {
        // Only the others' pictures fit, and the small window takes no taps on controls.
        ChirkutTheme(darkTheme = true) {
            val filled = Modifier.fillMaxSize().background(callColors().ground)
            VideoTiles(status.people, own = null, filled)
        }
        return
    }
    val named = (personToName(state.others, call.party.key) ?: call.party).toParty()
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
        if (granted.camera) engine.pictures.start()
    }
    if (ownCamera) return engine.pictures::stop
    return { askPermissions(true) }
}
