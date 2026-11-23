package app.chirkut.call

import app.chirkut.community.Delivery
import app.chirkut.messaging.Messenger
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/** Which call this is, with whom, and in which chat its steps travel. */
class CallLink(val callId: String, val peerKey: ByteArray, val chatId: String)

/**
 * Carries a call's steps as contents of kind call in the one-to-one chat with the other
 * person. What the other person sends comes back through [onCallContent].
 */
class MessagingSignalling(private val messenger: Messenger, private val link: CallLink) :
    CallSignalling {
    // Unlimited, so an offer that arrives while the phone rings waits for the engine.
    private val arrived = Channel<SignalMessage>(Channel.UNLIMITED)

    override val incoming: Flow<SignalMessage> = arrived.receiveAsFlow()

    override suspend fun send(message: SignalMessage) {
        val content = CallContent(link.callId, message, System.currentTimeMillis())
        // Every step wakes the other phone: between visits to the mailbox a step would wait.
        messenger.send(link.chatId, encodeCallContent(content), Delivery.Wake)
    }

    /** Takes a received item of kind call. Only this call's steps from this person count. */
    fun onCallContent(senderKey: ByteArray, content: ByteArray) {
        if (!senderKey.contentEquals(link.peerKey)) return
        val step = readCallContent(content) ?: return
        if (step.callId == link.callId) arrived.trySend(step.signal)
    }
}
