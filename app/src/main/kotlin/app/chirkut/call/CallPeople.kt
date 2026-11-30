package app.chirkut.call

import org.webrtc.VideoTrack

// Each phone sends its own copy of the voice and the picture to each other person, so a
// phone's upload grows with every person: pictures cost the most, so video calls are smaller.
private const val MOST_IN_VOICE_CALL = 6
private const val MOST_IN_VIDEO_CALL = 4

/** How many people a call may hold, the person themselves included. */
fun mostInCall(video: Boolean): Int = if (video) MOST_IN_VIDEO_CALL else MOST_IN_VOICE_CALL

/** One other person in a call: how the connection to them stands and the picture they send. */
data class CallParticipant(
    val person: CallPerson,
    val connection: CallConnection,
    val video: VideoTrack? = null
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
