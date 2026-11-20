package app.chirkut.call

/** What a call screen shows: the phase, the running time and the switches. */
data class CallState(
    val connection: CallConnection = CallConnection(CallPhase.Ringing),
    val elapsedSeconds: Long = 0,
    val muted: Boolean = false,
    val speaker: Boolean = false,
    val video: Boolean = false
) {
    val phase: CallPhase get() = connection.phase
    val reconnecting: Boolean get() = phase == CallPhase.Reconnecting
}
