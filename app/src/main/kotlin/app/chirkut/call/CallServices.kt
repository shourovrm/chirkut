package app.chirkut.call

import app.chirkut.community.Session
import app.chirkut.settings.AppSettings
import app.chirkut.storage.CallFailure
import app.chirkut.storage.CallHistoryDao

/** A member of the community, as a call shows them. */
class CallPerson(val key: ByteArray, val name: String)

/** What the call center needs from the rest of the app, for the calls of one community. */
interface CallServices {
    /** Where the calls of this community are noted. */
    val history: CallHistoryDao

    /** The member in this community, or null when the person has not been let in. */
    fun session(): Session?

    /** The id of the one-to-one chat with this member; the chat is started when none exists. */
    suspend fun chatWith(memberKey: ByteArray): String

    /** Whether a one-to-one chat with this member exists already. */
    suspend fun hasChatWith(memberKey: ByteArray): Boolean

    suspend fun nameOf(memberKey: ByteArray): String

    /** Writes [text] in the one-to-one chat with this member. */
    suspend fun sendText(memberKey: ByteArray, text: String)

    /** The person's own key, or null when the person has not joined. */
    fun ownKey(): ByteArray?

    /** The members a call can be made to, without the person themselves. */
    suspend fun people(): List<CallPerson>

    suspend fun settings(): AppSettings

    /** Whether the app is on screen: its own ringing screen then stands in for the notification. */
    fun appOnScreen(): Boolean
}

/** A call from this phone that nobody took, and the chat with the person it was made to. */
class UntakenCall(
    val party: CallPerson,
    val chatId: String,
    val video: Boolean,
    val failure: CallFailure
)

/** A call that connected and has ended, with the services of the community it was in. */
class FinishedCall(val party: CallPerson, val services: CallServices, val seconds: Long)

/** The call the phone is busy with, as the screens see it. */
sealed interface CurrentCall {
    val party: CallPerson

    /** An incoming call that rings and has not been answered; [others] are already in it. */
    class Ringing(
        val callId: String,
        override val party: CallPerson,
        val video: Boolean,
        val others: List<String> = emptyList()
    ) : CurrentCall

    /**
     * A call being set up or running, outgoing or answered. [startedHere] is true when this
     * person started it, also when someone added them back later.
     */
    class InCall(override val party: CallPerson, val engine: CallEngine, val startedHere: Boolean) :
        CurrentCall
}
