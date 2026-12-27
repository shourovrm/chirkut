package app.chirkut.ui.calls

import app.chirkut.storage.CallHistoryEntry
import app.chirkut.ui.components.dayOf

/** Calls in a row with the same person on one day that went the same way, newest first. */
class CallGroup(val calls: List<CallHistoryEntry>) {
    val latest: CallHistoryEntry get() = calls.first()
}

/** The history as the Calls tab lists it. [entries] come newest first. */
fun groupCalls(entries: List<CallHistoryEntry>): List<CallGroup> {
    val groups = mutableListOf<MutableList<CallHistoryEntry>>()
    for (entry in entries) {
        val last = groups.lastOrNull()
        if (last != null && belongTogether(last.first(), entry)) {
            last += entry
        } else {
            groups += mutableListOf(entry)
        }
    }
    return groups.map { CallGroup(it) }
}

private fun belongTogether(one: CallHistoryEntry, other: CallHistoryEntry): Boolean =
    one.who.memberKey == other.who.memberKey &&
        one.kind == other.kind &&
        one.direction() == other.direction() &&
        one.connected == other.connected &&
        one.failure == other.failure &&
        dayOf(one.timing.startedAtMillis) == dayOf(other.timing.startedAtMillis)
