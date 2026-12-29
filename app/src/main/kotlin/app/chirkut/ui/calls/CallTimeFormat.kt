package app.chirkut.ui.calls

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private const val DAYS_IN_WEEK = 7L
private const val SECONDS_IN_MINUTE = 60L
private const val SECONDS_IN_HOUR = 3600L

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
    // Not Duration.toSecondsPart(): it is missing before Android 12 and crashes there.
    val hours = seconds / SECONDS_IN_HOUR
    val minutes = seconds % SECONDS_IN_HOUR / SECONDS_IN_MINUTE
    val secondsLeft = seconds % SECONDS_IN_MINUTE
    if (hours == 0L) return "%d:%02d".format(minutes, secondsLeft)
    return "%d:%02d:%02d".format(hours, minutes, secondsLeft)
}
