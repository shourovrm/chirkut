package app.chirkut.ui.calls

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

class CallGroupTest {
    private val noon = LocalDateTime.of(2026, 11, 20, 12, 0)
        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun missed(person: String, at: Long) = CallHistoryEntry(
        who = CallWho(person, person),
        kind = CallKind(CallWay.Incoming, video = false),
        timing = CallTiming(at, durationSeconds = 0, missed = true)
    )

    private fun sizes(vararg entries: CallHistoryEntry) =
        groupCalls(entries.toList()).map { it.calls.size }

    @Test
    fun missedCallsInARowFromOnePersonShareARow() {
        assertEquals(listOf(2), sizes(missed("ab", noon), missed("ab", noon - 1)))
    }

    @Test
    fun anotherPersonAnotherResultAndAnotherDayStartARow() {
        val talked = missed("ab", noon - 2)
            .copy(timing = CallTiming(noon - 2, durationSeconds = 9, missed = false))

        assertEquals(
            listOf(1, 1, 1, 1),
            sizes(missed("cd", noon), missed("ab", noon - 1), talked, missed("ab", noon - DAY))
        )
    }
}
