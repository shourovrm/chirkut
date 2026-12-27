package app.chirkut.ui.conversation

import app.chirkut.storage.CallHistoryEntry
import app.chirkut.storage.CallKind
import app.chirkut.storage.CallTiming
import app.chirkut.storage.CallWay
import app.chirkut.storage.CallWho
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

private const val DAY = 86_400_000L

class ChatRowsTest {
    private val noon = LocalDateTime.of(2026, 11, 20, 12, 0)
        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun message(id: String, sentAt: Long) =
        ChatMessage(id, sender = null, time = "", content = TextContent(id), sentAt = sentAt)

    private fun call(id: Long, seconds: Long = 0, missed: Boolean = false) = CallHistoryEntry(
        id = id,
        who = CallWho("ab", "Rahim"),
        kind = CallKind(CallWay.Outgoing, video = false),
        timing = CallTiming(noon + id, seconds, missed)
    )

    private fun keys(rows: List<ChatRow>) = rows.filter { it !is DayRow }.map { it.key }

    @Test
    fun callsStandBetweenTheMessagesByTime() {
        val rows = chatRows(
            listOf(message("first", noon), message("last", noon + 2)),
            listOf(call(id = 3), call(id = 1))
        )

        assertEquals(listOf("first", "call-1", "last", "call-3"), keys(rows))
    }

    @Test
    fun eachDayHasOneHeading() {
        val rows = chatRows(
            listOf(message("a", noon), message("b", noon + 1), message("c", noon + DAY)),
            calls = emptyList()
        )

        assertEquals(
            listOf("day-2026-11-20", "a", "b", "day-2026-11-21", "c"),
            rows.map { it.key }
        )
    }

    @Test
    fun answeredCallsInARowFoldUntilOpened() {
        val calls = listOf(call(1, seconds = 5), call(2, seconds = 5), call(3, seconds = 5))

        assertEquals(listOf("calls-1"), keys(chatRows(emptyList(), calls)))
        assertEquals(
            listOf("calls-1", "call-1", "call-2", "call-3"),
            keys(chatRows(emptyList(), calls, opened = setOf("calls-1")))
        )
    }

    @Test
    fun missedCallsInARowShareALineAndEndAFold() {
        val calls = listOf(
            call(1, seconds = 5),
            call(2, missed = true),
            call(3, missed = true),
            call(4, seconds = 5)
        )

        assertEquals(listOf("call-1", "missed-2", "call-4"), keys(chatRows(emptyList(), calls)))
    }

    @Test
    fun aMessageEndsARunOfMissedCalls() {
        val calls = listOf(call(1, missed = true), call(3, missed = true))

        assertEquals(
            listOf("missed-1", "between", "missed-3"),
            keys(chatRows(listOf(message("between", noon + 2)), calls))
        )
    }
}
