package app.chirkut.ui.call

import app.chirkut.call.CallPhase

/** The person on the other end of a call. */
data class CallParty(val name: String, val initials: String, val colorIndex: Int)

/**
 * What a call screen shows: the running time as text, whether low data is on, how the call
 * stands, and the Mute and Speaker switches. The defaults are those of a call in progress.
 */
data class CallStatus(
    val elapsed: String,
    val lowData: Boolean,
    val phase: CallPhase = CallPhase.Connected,
    val muted: Boolean = false,
    val speaker: Boolean = false
)

data class CallActions(
    val onEnd: () -> Unit,
    val onVideo: () -> Unit,
    val onSwitchCamera: () -> Unit = {},
    val onMute: (Boolean) -> Unit = {},
    val onSpeaker: (Boolean) -> Unit = {}
)

data class IncomingActions(val onDecline: () -> Unit, val onAnswer: () -> Unit)
