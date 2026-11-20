package app.chirkut.call

enum class CallPhase { Ringing, Connecting, Connected, Reconnecting, Ended }

enum class EndReason { HungUp, ConnectionLost, Declined, Failed }

enum class CallEvent { Answered, MediaConnected, MediaLost, Tick, HungUp, Declined, Failed }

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
            CallEvent.HungUp -> ended(EndReason.HungUp)
            CallEvent.Declined -> ended(EndReason.Declined)
            CallEvent.Failed -> ended(EndReason.Failed)
            CallEvent.Answered -> answered()
            CallEvent.MediaConnected -> mediaConnected()
            CallEvent.MediaLost -> mediaLost(nowMillis)
            CallEvent.Tick -> ticked(nowMillis)
        }
    }

    private fun ended(reason: EndReason) = CallConnection(CallPhase.Ended, endReason = reason)

    private fun answered() =
        if (phase == CallPhase.Ringing) CallConnection(CallPhase.Connecting) else this

    private fun mediaConnected() =
        if (phase == CallPhase.Connected) this else CallConnection(CallPhase.Connected)

    private fun mediaLost(nowMillis: Long) =
        if (phase == CallPhase.Connected) {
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
