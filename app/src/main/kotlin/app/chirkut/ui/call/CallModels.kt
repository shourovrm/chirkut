package app.chirkut.ui.call

/** The person on the other end of a call. */
data class CallParty(val name: String, val initials: String, val colorIndex: Int)

/** The running time, as the screen shows it, and whether low data is on. */
data class CallStatus(val elapsed: String, val lowData: Boolean)

data class CallActions(
    val onEnd: () -> Unit,
    val onVideo: () -> Unit,
    val onSwitchCamera: () -> Unit = {}
)

data class IncomingActions(val onDecline: () -> Unit, val onAnswer: () -> Unit)

package app.chirkut.ui.call

/** The person on the other end of a call. */
data class CallParty(val name: String, val initials: String, val colorIndex: Int)

/** The running time, as the screen shows it, and whether low data is on. */
data class CallStatus(val elapsed: String, val lowData: Boolean)

data class CallActions(
    val onEnd: () -> Unit,
    val onVideo: () -> Unit,
    val onSwitchCamera: () -> Unit = {}
)

data class IncomingActions(val onDecline: () -> Unit, val onAnswer: () -> Unit)
