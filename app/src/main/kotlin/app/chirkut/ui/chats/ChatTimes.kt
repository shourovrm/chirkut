package app.chirkut.ui.chats

import android.content.Context
import android.text.format.DateUtils
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val ClockFormat = DateTimeFormatter.ofPattern("H:mm")

/** The time of day of a moment, as 9:12. */
fun formatClock(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(ClockFormat)

/** The time on a chat row: the clock for today, otherwise a short date such as 12 Nov. */
fun formatChatTime(context: Context, millis: Long): String {
    if (DateUtils.isToday(millis)) return formatClock(millis)
    val flags = DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_ALL
    return DateUtils.formatDateTime(context, millis, flags)
}

/** The date and time of a notice, for example Today, 9:12. */
fun formatNoticeTime(context: Context, millis: Long): String =
    DateUtils.getRelativeDateTimeString(
        context,
        millis,
        DateUtils.MINUTE_IN_MILLIS,
        DateUtils.WEEK_IN_MILLIS,
        0
    ).toString()
