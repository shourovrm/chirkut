package app.chirkut.ui.call

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.chirkut.call.CallEngine
import app.chirkut.call.CallPhase
import app.chirkut.call.CallState

/**
 * The screen of a call run by [engine]: Incoming call while it rings for the person, then
 * the Call or Video call screen. [onFinished] is called once the call has ended.
 */
@Composable
fun LiveCallScreen(party: CallParty, engine: CallEngine, onFinished: () -> Unit) {
    val state by engine.state.collectAsState()
    LaunchedEffect(state.phase) {
        if (state.phase == CallPhase.Ended) onFinished()
    }
    if (engine.isIncoming && state.phase == CallPhase.Ringing) {
        val actions = IncomingActions(onDecline = engine::hangUp, onAnswer = engine::answer)
        IncomingCallScreen(party, state.video, actions)
    } else {
        RunningCallScreen(party, engine, state)
    }
}

@Composable
private fun RunningCallScreen(party: CallParty, engine: CallEngine, state: CallState) {
    val status = state.toStatus(engine.lowData, videoFeeds(engine))
    val actions = CallActions(
        onEnd = engine::hangUp,
        onVideo = rememberVideoToggle(engine, ownCamera = status.feeds?.local?.track != null),
        onSwitchCamera = engine::switchCamera,
        onMute = engine::setMuted,
        onSpeaker = engine::setSpeaker
    )
    if (state.video) VideoCallScreen(party, status, actions) else CallScreen(party, status, actions)
}

@Composable
private fun videoFeeds(engine: CallEngine): VideoFeeds {
    val remote by engine.remoteVideo.collectAsState()
    val local by engine.localVideo.collectAsState()
    return VideoFeeds(
        remote = VideoFeed(remote, engine.eglContext),
        local = VideoFeed(local, engine.eglContext, own = true)
    )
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
