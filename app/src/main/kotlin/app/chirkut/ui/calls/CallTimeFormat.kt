package app.chirkut.ui.calls

import app.chirkut.call.CallPerson
import app.chirkut.sample.CallDirection
import app.chirkut.sample.CallRecord
import app.chirkut.storage.CallHistoryEntry
import app.chirkut.storage.CallWay
import app.chirkut.ui.call.toParty
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private const val DAYS_IN_WEEK = 7L

/**
 * The short time of a call, as docs/copy.md has it: 9:12 today, Yesterday, Mon within a
 * week, and 12 Nov after that. [yesterday] is the word for the second case.
 */
fun formatCallTime(started: LocalDateTime, now: LocalDateTime, yesterday: String): String {
    val days = ChronoUnit.DAYS.between(started.toLocalDate(), now.toLocalDate())
    if (days == 1L) return yesterday
    val pattern = when {
        days <= 0L -> "H:mm"
        days < DAYS_IN_WEEK -> "EEE"
        else -> "d MMM"
    }
    return started.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
}

/** How long a call lasted: 1:05, or 1:02:05 from an hour on. */
fun formatCallLength(seconds: Long): String {
    val duration = Duration.ofSeconds(seconds)
    if (duration.toHours() == 0L) {
        return "%d:%02d".format(duration.toMinutes(), duration.toSecondsPart())
    }
    return "%d:%02d:%02d".format(
        duration.toHours(),
        duration.toMinutesPart(),
        duration.toSecondsPart()
    )
}

/** A call of the history as the Calls tab lists it. */
fun CallHistoryEntry.toRecord(now: LocalDateTime, yesterday: String): CallRecord {
    val party = CallPerson(who.memberKey.hexToByteArray(), who.name).toParty()
    val direction = when {
        timing.missed -> CallDirection.Missed
        kind.way == CallWay.Incoming -> CallDirection.Incoming
        else -> CallDirection.Outgoing
    }
    val started = LocalDateTime.ofInstant(
        Instant.ofEpochMilli(timing.startedAtMillis),
        ZoneId.systemDefault()
    )
    return CallRecord(
        name = party.name,
        initials = party.initials,
        colorIndex = party.colorIndex,
        direction = direction,
        time = formatCallTime(started, now, yesterday),
        video = kind.video,
        memberKey = party.memberKey
    )
}
