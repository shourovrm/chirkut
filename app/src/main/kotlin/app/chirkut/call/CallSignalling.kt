package app.chirkut.call

import kotlinx.coroutines.flow.Flow

/** What two phones tell each other to set a call up and to end it. */
sealed interface SignalMessage {
    /**
     * [with] holds the hex keys of the others already in the call, for the ringing screen.
     * [starter] is the hex key of whoever started the call; null means the sender did.
     */
    data class Offer(
        val sdp: String,
        val with: List<String> = emptyList(),
        val starter: String? = null
    ) : SignalMessage

    /** The callee's phone has started to ring. */
    data object Ringing : SignalMessage

    data class Answer(val sdp: String) : SignalMessage

    data class Candidate(val sdpMid: String?, val sdpMLineIndex: Int, val sdp: String) :
        SignalMessage

    data object HangUp : SignalMessage

    /** The person who started the call ends it for everyone. From anyone else it is a hang-up. */
    data object EndForEveryone : SignalMessage

    /** The callee refuses a call that has not been answered, or is busy. */
    data object Decline : SignalMessage

    /**
     * The hex keys of everyone the sender is connected with in the call. The receiver
     * connects to anyone it has not met yet, so that everyone in the call meets everyone.
     */
    data class Members(val keys: List<String>) : SignalMessage

    /** The sender turned their microphone off or on. An older version leaves it out. */
    data class Microphone(val muted: Boolean) : SignalMessage
}

/** The way messages reach the other phone. Nothing implements it for real yet. */
interface CallSignalling {
    /** The messages that arrive from the other phone, oldest first. */
    val incoming: Flow<SignalMessage>

    suspend fun send(message: SignalMessage)
}
