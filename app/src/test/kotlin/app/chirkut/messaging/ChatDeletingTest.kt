package app.chirkut.messaging

import app.chirkut.storage.MessageState
import app.chirkut.storage.StoredBody
import app.chirkut.storage.StoredMessage
import org.junit.Assert.assertEquals
import org.junit.Test

class ChatDeletingTest {
    private fun message(content: Content): StoredMessage {
        val json = encodeContent(content).decodeToString()
        val body = StoredBody(content.at, content.kind, json)
        return StoredMessage(content.id, "chat", "sender", body, MessageState.Delivered)
    }

    private fun file(fileId: String) =
        FileBody("id-$fileId", 1, SealedFile(fileId, "key", "name.txt", 1, "text/plain", null))

    @Test
    fun theFilesOfMessagesAreFoundAndTextHasNone() {
        val messages = listOf(message(file("abc-1")), message(TextBody("t", 2, "hello")))

        assertEquals(listOf("abc-1"), fileIdsIn(messages))
    }

    @Test
    fun anIdThatCouldNameAnotherFolderIsLeftAlone() {
        val messages = listOf(message(file("..")), message(file("a/b")))

        assertEquals(emptyList<String>(), fileIdsIn(messages))
    }
}
