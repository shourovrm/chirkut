package app.chirkut.call

/** Calling until the other phone says it rings. An incoming call starts as Ringing. */
enum class CallPhase { Calling, Ringing, Connecting, Connected, Reconnecting, Ended }

enum class EndReason { HungUp, ConnectionLost, Declined, NotAnswered, Failed }

/** [endReason] is set for the events that end the call. */
enum class CallEvent(val endReason: EndReason? = null) {
    Rang,
    Answered,
    MediaConnected,
    MediaLost,
    Tick,
    HungUp(EndReason.HungUp),
    Declined(EndReason.Declined),

    /** The time a call may ring ran out. */
    NotAnswered(EndReason.NotAnswered),
    Failed(EndReason.Failed)
}

/** How long a lost connection may take to come back before the call ends. */
const val RECONNECT_GRACE_MILLIS = 30_000L

/** Where a call stands. A call that loses its connection waits before it gives up. */
data class CallConnection(
    val phase: CallPhase,
    val reconnectingSince: Long? = null,
    val endReason: EndReason? = null
) {
    fun on(event: CallEvent, nowMillis: Long): CallConnection {
        if (phase == CallPhase.Ended) return this
        return when (event) {
            CallEvent.HungUp, CallEvent.Declined, CallEvent.NotAnswered, CallEvent.Failed ->
                ended(event.endReason)
            CallEvent.Rang -> rang()
            CallEvent.Answered -> answered()
            CallEvent.MediaConnected -> mediaConnected()
            CallEvent.MediaLost -> mediaLost(nowMillis)
            CallEvent.Tick -> ticked(nowMillis)
        }
    }

    private fun ended(reason: EndReason?) = CallConnection(CallPhase.Ended, endReason = reason)

    private fun rang() = if (phase == CallPhase.Calling) CallConnection(CallPhase.Ringing) else this

    private fun answered(): CallConnection {
        val waiting = phase == CallPhase.Calling || phase == CallPhase.Ringing
        return if (waiting) CallConnection(CallPhase.Connecting) else this
    }

    private fun mediaConnected() =
        if (phase == CallPhase.Connected) this else CallConnection(CallPhase.Connected)

    private fun mediaLost(nowMillis: Long) = if (phase == CallPhase.Connected) {
        CallConnection(CallPhase.Reconnecting, reconnectingSince = nowMillis)
    } else {
        this
    }

    private fun ticked(nowMillis: Long): CallConnection {
        val since = reconnectingSince ?: return this
        val waited = nowMillis - since
        return if (waited >= RECONNECT_GRACE_MILLIS) ended(EndReason.ConnectionLost) else this
    }
}
