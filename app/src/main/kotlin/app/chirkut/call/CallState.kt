package app.chirkut.call

/** What a call screen shows: how the call stands, who is in it, the time and the switches. */
data class CallState(
    val connection: CallConnection = CallConnection(CallPhase.Ringing),
    val people: List<CallParticipant> = emptyList(),
    val elapsedSeconds: Long = 0,
    val muted: Boolean = false,
    val sound: CallSound = CallSound(AudioRoute.Earpiece),
    val ownVideo: Boolean = false,
    val weak: Boolean = false
) {
    val phase: CallPhase get() = connection.phase
    val reconnecting: Boolean get() = phase == CallPhase.Reconnecting

    /** The others still in the call or still being called; someone who left is not. */
    val others: List<CallParticipant>
        get() = people.filter { it.connection.phase != CallPhase.Ended }

    /** How many people are connected, the person themselves included. */
    val connectedCount: Int
        get() = others.count { it.connection.phase == CallPhase.Connected } + 1

    /** A video call while any picture is sent, ours or someone else's. */
    val video: Boolean get() = ownVideo || others.any { it.video != null }
}
