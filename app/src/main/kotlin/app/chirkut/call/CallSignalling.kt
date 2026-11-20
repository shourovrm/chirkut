package app.chirkut.call

import kotlinx.coroutines.flow.Flow

/** What two phones tell each other to set a call up and to end it. */
sealed interface SignalMessage {
    data class Offer(val sdp: String) : SignalMessage

    data class Answer(val sdp: String) : SignalMessage

    data class Candidate(val sdpMid: String?, val sdpMLineIndex: Int, val sdp: String) :
        SignalMessage

    data object HangUp : SignalMessage

    /** The callee refuses a call that has not been answered, or is busy. */
    data object Decline : SignalMessage
}

/** The way messages reach the other phone. Nothing implements it for real yet. */
interface CallSignalling {
    /** The messages that arrive from the other phone, oldest first. */
    val incoming: Flow<SignalMessage>

    suspend fun send(message: SignalMessage)
}
