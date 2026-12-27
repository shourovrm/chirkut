package app.chirkut.call

import org.webrtc.VideoTrack

/**
 * One other person in a call: how the connection to them stands, the picture they send, and
 * whether they are muted or speaking.
 */
data class CallParticipant(
    val person: CallPerson,
    val connection: CallConnection,
    val video: VideoTrack? = null,
    val muted: Boolean = false,
    val speaking: Boolean = false
) {
    val key: String get() = person.key.toHexString()
}

/**
 * The person a call screen names: the one the call started with, whose key is [firstKey],
 * or someone still in the call once they have left. Null when nobody is in it.
 */
fun personToName(others: List<CallParticipant>, firstKey: ByteArray): CallPerson? {
    val first = others.firstOrNull { it.person.key.contentEquals(firstKey) }
    return (first ?: others.firstOrNull())?.person
}

// The call as a whole is as far along as its best connection.
private val bestFirst = listOf(
    CallPhase.Connected,
    CallPhase.Reconnecting,
    CallPhase.Connecting,
    CallPhase.Ringing,
    CallPhase.Calling
)

/**
 * How the call as a whole stands: as well as its best connection. It has ended only when
 * every connection has, and then for the reason the last one ended.
 */
fun overallConnection(people: List<CallParticipant>, lastEnded: CallConnection?): CallConnection {
    for (phase in bestFirst) {
        val best = people.firstOrNull { it.connection.phase == phase }
        if (best != null) return best.connection
    }
    return lastEnded ?: CallConnection(CallPhase.Ringing)
}
