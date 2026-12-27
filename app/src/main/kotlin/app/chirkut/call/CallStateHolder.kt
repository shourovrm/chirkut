package app.chirkut.call

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.webrtc.VideoTrack

private const val MILLIS_PER_SECOND = 1000L

/**
 * Keeps the CallState of one call: the connection to each person, and the call as a whole.
 * [onPeerChanged] hears each change of one connection, and [onEnded] says once that the
 * whole call has ended.
 */
class CallStateHolder(
    private val onPeerChanged: (key: String, before: CallConnection, after: CallConnection) -> Unit,
    private val onEnded: (EndReason) -> Unit
) {
    private val current = MutableStateFlow(CallState())
    private var connectedAtMillis = 0L
    private var lastEnded: CallConnection? = null

    val state: StateFlow<CallState> = current.asStateFlow()

    /** How many times the connection was lost and came back, or was lost for good. */
    var reconnects = 0
        private set

    /** Adds a person to the call, or brings back one who left. */
    @Synchronized
    fun add(person: CallPerson, connection: CallConnection) {
        val added = CallParticipant(person, connection)
        val others = current.value.people.filter { it.key != added.key }
        commit(others + added)
    }

    /** Hands [event] to the connection with every person. */
    @Synchronized
    fun dispatch(event: CallEvent) {
        val now = SystemClock.elapsedRealtime()
        commit(current.value.people.map { it.copy(connection = it.connection.on(event, now)) })
    }

    /** Hands [event] to the connection with the person whose hex key is [key]. */
    @Synchronized
    fun dispatchFor(key: String, event: CallEvent) {
        val now = SystemClock.elapsedRealtime()
        commit(
            current.value.people.map {
                if (it.key == key) it.copy(connection = it.connection.on(event, now)) else it
            }
        )
    }

    /** The picture the person whose hex key is [key] sends, or null when they send none. */
    @Synchronized
    fun setVideo(key: String, track: VideoTrack?) {
        val people = current.value.people.map { if (it.key == key) it.copy(video = track) else it }
        current.value = current.value.copy(people = people)
    }

    /** Whether the person whose hex key is [key] turned their microphone off. */
    @Synchronized
    fun setMuted(key: String, muted: Boolean) {
        val people = current.value.people.map { if (it.key == key) it.copy(muted = muted) else it }
        current.value = current.value.copy(people = people)
    }

    /** Marks those whose hex keys are in [keys] as speaking, and nobody else. */
    @Synchronized
    fun setSpeaking(keys: Set<String>) {
        val people = current.value.people.map { it.copy(speaking = it.key in keys) }
        current.value = current.value.copy(people = people)
    }

    /** Called every second: lets the grace time run out and moves the running time on. */
    fun tick() {
        dispatch(CallEvent.Tick)
        val now = SystemClock.elapsedRealtime()
        change { state ->
            if (connectedAtMillis == 0L || state.phase == CallPhase.Ended) {
                state
            } else {
                state.copy(elapsedSeconds = (now - connectedAtMillis) / MILLIS_PER_SECOND)
            }
        }
    }

    @Synchronized
    fun change(transform: (CallState) -> CallState) {
        current.value = transform(current.value)
    }

    private fun commit(people: List<CallParticipant>) {
        val before = current.value
        val changed = people.filter { person ->
            before.people.firstOrNull { it.key == person.key }?.connection != person.connection
        }
        for (person in changed) {
            if (person.connection.phase == CallPhase.Ended) lastEnded = person.connection
        }
        val after = before.copy(people = people, connection = overallConnection(people, lastEnded))
        current.value = after
        noteTransitions(before.connection, after.connection)
        for (person in changed) {
            val was = before.people.firstOrNull { it.key == person.key }?.connection
            if (was != null) onPeerChanged(person.key, was, person.connection)
        }
        if (before.phase != CallPhase.Ended && after.phase == CallPhase.Ended) {
            onEnded(requireNotNull(after.connection.endReason))
        }
    }

    private fun noteTransitions(before: CallConnection, after: CallConnection) {
        if (before.phase != CallPhase.Connected &&
            after.phase == CallPhase.Connected &&
            connectedAtMillis == 0L
        ) {
            connectedAtMillis = SystemClock.elapsedRealtime()
        }
        if (before.phase != CallPhase.Reconnecting && after.phase == CallPhase.Reconnecting) {
            reconnects += 1
        }
    }
}
