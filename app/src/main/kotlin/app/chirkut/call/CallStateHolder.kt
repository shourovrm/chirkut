package app.chirkut.call

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update

private const val MILLIS_PER_SECOND = 1000L

/** Keeps the CallState of one call, and says once when the call has ended. */
class CallStateHolder(private val onEnded: (EndReason) -> Unit) {
    private val current = MutableStateFlow(CallState())
    private var connectedAtMillis = 0L

    val state: StateFlow<CallState> = current.asStateFlow()

    /** How many times the connection was lost and came back, or was lost for good. */
    var reconnects = 0
        private set

    @Synchronized
    fun dispatch(event: CallEvent) {
        val now = SystemClock.elapsedRealtime()
        val before = current.getAndUpdate { it.copy(connection = it.connection.on(event, now)) }
            .connection
        val after = before.on(event, now)
        if (before.phase != CallPhase.Connected &&
            after.phase == CallPhase.Connected &&
            connectedAtMillis == 0L
        ) {
            connectedAtMillis = now
        }
        if (before.phase != CallPhase.Reconnecting && after.phase == CallPhase.Reconnecting) {
            reconnects += 1
        }
        if (before.phase != CallPhase.Ended && after.phase == CallPhase.Ended) {
            onEnded(requireNotNull(after.endReason))
        }
    }

    /** Called every second: lets the grace time run out and moves the running time on. */
    fun tick() {
        dispatch(CallEvent.Tick)
        val now = SystemClock.elapsedRealtime()
        current.update { state ->
            if (connectedAtMillis == 0L || state.phase == CallPhase.Ended) {
                state
            } else {
                state.copy(elapsedSeconds = (now - connectedAtMillis) / MILLIS_PER_SECOND)
            }
        }
    }

    fun change(transform: (CallState) -> CallState) = current.update(transform)
}
