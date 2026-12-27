package app.chirkut.call

import android.util.Log
import app.chirkut.community.Delivery
import app.chirkut.community.ServerException
import app.chirkut.messaging.Messenger
import app.chirkut.testreports.traceCall
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

private const val TAG = "MessagingSignalling"
private const val RETRIES = 2
private const val RETRY_MILLIS = 1_000L

/** Which call this is, with whom, and in which chat its steps travel. */
class CallLink(val callId: String, val peerKey: ByteArray, val chatId: String)

/**
 * Carries a call's steps as contents of kind call in the one-to-one chat with the other
 * person. What the other person sends comes back through [onCallContent].
 */
class MessagingSignalling(private val messenger: Messenger, val link: CallLink) :
    CallSignalling {
    // Unlimited, so an offer that arrives while the phone rings waits for the engine.
    private val arrived = Channel<SignalMessage>(Channel.UNLIMITED)

    override val incoming: Flow<SignalMessage> = arrived.receiveAsFlow()

    /**
     * A step that does not get through is tried again, because a short loss of the network
     * must not end a call. After that, only a step the call cannot do without throws.
     */
    override suspend fun send(message: SignalMessage) {
        val content = CallContent(link.callId, message, System.currentTimeMillis())
        val bytes = encodeCallContent(content)
        repeat(RETRIES) {
            if (trySend(message, bytes)) return
            delay(RETRY_MILLIS)
        }
        if (message.needed) deliver(message, bytes) else trySend(message, bytes)
    }

    private suspend fun trySend(message: SignalMessage, bytes: ByteArray): Boolean = try {
        deliver(message, bytes)
        true
    } catch (failed: ServerException) {
        Log.w(TAG, "A call step was not sent, status ${failed.status}", failed)
        false
    }

    private suspend fun deliver(message: SignalMessage, bytes: ByteArray) {
        messenger.send(link.chatId, bytes, message.delivery)
        traceCall(link.callId, "sent " + stepName(message))
    }

    /** Takes a received item of kind call. Only this call's steps from this person count. */
    fun onCallContent(senderKey: ByteArray, content: ByteArray) {
        if (!senderKey.contentEquals(link.peerKey)) return
        val step = readCallContent(content) ?: return
        if (step.callId == link.callId) arrived.trySend(step.signal)
    }
}

// Without its offer or answer a call cannot connect. It can without one of its routes, and
// a hang-up that does not arrive is noticed when the sound stops.
private val SignalMessage.needed: Boolean
    get() = this is SignalMessage.Offer || this is SignalMessage.Answer

// A call starts, is answered and ends with urgent steps. The others come while both phones
// are awake and listening.
private val SignalMessage.delivery: Delivery
    get() = when (this) {
        is SignalMessage.Offer, is SignalMessage.Answer -> Delivery.Urgent
        SignalMessage.HangUp, SignalMessage.EndForEveryone, SignalMessage.Decline ->
            Delivery.Urgent
        SignalMessage.Ringing, is SignalMessage.Candidate, is SignalMessage.Members,
        is SignalMessage.Microphone -> Delivery.Quiet
    }
