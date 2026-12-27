package app.chirkut.ui.conversation

import app.chirkut.storage.CallHistoryEntry
import app.chirkut.ui.calls.connected
import app.chirkut.ui.components.dayOf
import java.time.LocalDate

// Fewer answered calls than this in a row are shown one by one.
private const val FEWEST_TO_FOLD = 3

/** One row of an open chat: a message, one or more calls with the person, or a day's heading. */
sealed interface ChatRow {
    val key: String
}

class DayRow(val day: LocalDate) : ChatRow {
    override val key = "day-$day"
}

class MessageRow(val message: ChatMessage) : ChatRow {
    override val key = message.id
}

class CallRow(val call: CallHistoryEntry) : ChatRow {
    override val key = "call-" + call.id
}

/** Missed calls in a row, oldest first. */
class MissedCallsRow(val calls: List<CallHistoryEntry>) : ChatRow {
    override val key = "missed-" + calls.first().id
}

/** The line that answered calls in a row fold into, oldest first. [open] shows them under it. */
class FoldedCallsRow(val calls: List<CallHistoryEntry>, val open: Boolean) : ChatRow {
    override val key = foldKey(calls)
}

private fun foldKey(calls: List<CallHistoryEntry>) = "calls-" + calls.first().id

/**
 * The messages and the calls of a chat in the order they happened, oldest first, with a heading
 * over each day. The folded calls whose key is in [opened] are listed one by one.
 */
fun chatRows(
    messages: List<ChatMessage>,
    calls: List<CallHistoryEntry>,
    opened: Set<String> = emptySet()
): List<ChatRow> {
    val moments = messages.map { Moment(it.sentAt, message = it) } +
        calls.map { Moment(it.timing.startedAtMillis, call = it) }
    val rows = mutableListOf<ChatRow>()
    for ((day, ofDay) in moments.sortedBy { it.at }.groupBy { dayOf(it.at) }) {
        // The messages of a sample chat have no moment.
        if (ofDay.first().at > 0) rows += DayRow(day)
        rows += rowsOfDay(ofDay, opened)
    }
    return rows
}

private class Moment(
    val at: Long,
    val message: ChatMessage? = null,
    val call: CallHistoryEntry? = null
)

private fun rowsOfDay(moments: List<Moment>, opened: Set<String>): List<ChatRow> {
    val rows = mutableListOf<ChatRow>()
    val run = mutableListOf<CallHistoryEntry>()
    for (moment in moments) {
        val runEnds = moment.call == null || !joins(run, moment.call)
        if (runEnds) {
            rows += rowsOfRun(run.toList(), opened)
            run.clear()
        }
        if (moment.call != null) run += moment.call
        if (moment.message != null) rows += MessageRow(moment.message)
    }
    return rows + rowsOfRun(run, opened)
}

// Missed calls join missed ones, and answered calls answered ones. The rest stand alone.
private fun joins(run: List<CallHistoryEntry>, call: CallHistoryEntry): Boolean {
    val last = run.lastOrNull() ?: return true
    return (last.timing.missed && call.timing.missed) || (last.connected && call.connected)
}

private fun rowsOfRun(run: List<CallHistoryEntry>, opened: Set<String>): List<ChatRow> {
    val oneByOne = run.map { CallRow(it) }
    return when {
        run.any { it.timing.missed } -> listOf(MissedCallsRow(run))
        run.size < FEWEST_TO_FOLD -> oneByOne
        foldKey(run) in opened -> listOf(FoldedCallsRow(run, open = true)) + oneByOne
        else -> listOf(FoldedCallsRow(run, open = false))
    }
}
