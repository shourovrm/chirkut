package app.chirkut.ui.call

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.chirkut.call.CallEngine
import app.chirkut.call.CallPhase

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
    val status = state.toStatus(engine.lowData)
    val ringing = engine.isIncoming && state.phase == CallPhase.Ringing
    if (ringing) {
        val actions = IncomingActions(onDecline = engine::hangUp, onAnswer = engine::answer)
        IncomingCallScreen(party, state.video, actions)
        return
    }
    val actions = CallActions(
        onEnd = engine::hangUp,
        onVideo = engine::addVideo,
        onSwitchCamera = engine::switchCamera,
        onMute = engine::setMuted,
        onSpeaker = engine::setSpeaker
    )
    if (state.video) VideoCallScreen(party, status, actions) else CallScreen(party, status, actions)
}
