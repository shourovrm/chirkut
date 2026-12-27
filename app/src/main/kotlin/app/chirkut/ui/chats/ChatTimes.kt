package app.chirkut.ui.chats

import android.content.Context
import android.text.format.DateUtils
import app.chirkut.R
import app.chirkut.ui.calls.formatCallTime
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val ClockFormat = DateTimeFormatter.ofPattern("H:mm")

/** The time of day of a moment, as 9:12. */
fun formatClock(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(ClockFormat)

/** The time on a chat row, in the same words as the time of a call. */
fun formatChatTime(context: Context, millis: Long): String {
    val at = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault())
    return formatCallTime(at, LocalDateTime.now(), context.getString(R.string.calls_yesterday))
}

/** The date and time of a notice, for example Today, 9:12. */
fun formatNoticeTime(context: Context, millis: Long): String = DateUtils.getRelativeDateTimeString(
    context,
    millis,
    DateUtils.MINUTE_IN_MILLIS,
    DateUtils.WEEK_IN_MILLIS,
    0
).toString()
