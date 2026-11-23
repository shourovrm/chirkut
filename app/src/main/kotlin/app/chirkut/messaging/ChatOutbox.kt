package app.chirkut.messaging

import android.util.Log
import app.chirkut.community.Delivery
import app.chirkut.community.ServerException
import app.chirkut.storage.MessageDao
import app.chirkut.storage.MessageState
import app.chirkut.storage.StoredBody
import app.chirkut.storage.StoredMessage
import kotlinx.coroutines.CancellationException

private const val TAG = "ChatOutbox"

/** Sends contents: a shown content is stored as sending, then marked sent or failed. */
class ChatOutbox(
    private val messages: MessageDao,
    private val messenger: Messenger,
    private val ownKey: String
) {
    suspend fun send(chatId: String, content: Content) {
        val bytes = encodeContent(content)
        if (content.isShown) {
            val body = StoredBody(content.at, content.kind, bytes.decodeToString())
            messages.insert(StoredMessage(content.id, chatId, ownKey, body, MessageState.Sending))
        }
        // What the other person will see wakes their phone, and so does taking a message back,
        // so its notification goes away too.
        val wakes = content.isShown || content is DeleteBody
        val delivery = if (wakes) Delivery.Wake else Delivery.Quiet
        val state = deliver(chatId, bytes, delivery)
        if (content.isShown) messages.setState(content.id, state)
    }

    /** Stores a shown content of the chat with oneself as read: it goes to nobody. */
    suspend fun keep(chatId: String, content: Content) {
        if (!content.isShown) return
        val body = StoredBody(content.at, content.kind, encodeContent(content).decodeToString())
        messages.insert(StoredMessage(content.id, chatId, ownKey, body, MessageState.Read))
    }

    // Both failures are ones the person can retry: the server did not answer, or a member has
    // no key package left. Anything else is a bug and is left to crash.
    private suspend fun deliver(
        chatId: String,
        bytes: ByteArray,
        delivery: Delivery
    ): MessageState = try {
        messenger.send(chatId, bytes, delivery)
        MessageState.Sent
    } catch (e: CancellationException) {
        // A cancellation is an IllegalStateException too; it is not a failed send.
        throw e
    } catch (e: ServerException) {
        failed(e)
    } catch (e: IllegalStateException) {
        failed(e)
    }

    private fun failed(cause: Exception): MessageState {
        Log.w(TAG, "a message was not sent", cause)
        return MessageState.Failed
    }
}
