package app.chirkut.messaging

import android.util.Log
import app.chirkut.community.ServerException
import app.chirkut.storage.MessageDao
import app.chirkut.storage.MessageState
import app.chirkut.storage.StoredBody
import app.chirkut.storage.StoredMessage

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
        val state = deliver(chatId, bytes)
        if (content.isShown) messages.setState(content.id, state)
    }

    // Both failures are ones the person can retry: the server did not answer, or a member has
    // no key package left. Anything else is a bug and is left to crash.
    private suspend fun deliver(chatId: String, bytes: ByteArray): MessageState = try {
        messenger.send(chatId, bytes)
        MessageState.Sent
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
