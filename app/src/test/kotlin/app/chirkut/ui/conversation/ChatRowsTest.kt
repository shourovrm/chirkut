package app.chirkut.ui.conversation

import app.chirkut.storage.CallHistoryEntry
import app.chirkut.storage.CallKind
import app.chirkut.storage.CallTiming
import app.chirkut.storage.CallWay
import app.chirkut.storage.CallWho
import org.junit.Assert.assertEquals
import org.junit.Test

class ChatRowsTest {
    private fun message(id: String, sentAt: Long) =
        ChatMessage(id, sender = null, time = "", content = TextContent(id), sentAt = sentAt)

    private fun call(id: Long, startedAt: Long) = CallHistoryEntry(
        id = id,
        who = CallWho("ab", "Rahim"),
        kind = CallKind(CallWay.Outgoing, video = false),
        timing = CallTiming(startedAt, durationSeconds = 0, missed = false)
    )

    @Test
    fun callsStandBetweenTheMessagesByTime() {
        val rows = chatRows(
            listOf(message("first", 10), message("last", 30)),
            listOf(call(id = 2, startedAt = 40), call(id = 1, startedAt = 20))
        )

        assertEquals(listOf("first", "call-1", "last", "call-2"), rows.map { it.key })
    }
}
