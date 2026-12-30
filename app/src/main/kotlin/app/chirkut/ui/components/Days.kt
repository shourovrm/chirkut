package app.chirkut.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private const val DAYS_IN_WEEK = 7L

/** The day of a moment, where the phone is. */
fun dayOf(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()

/** A day and its month, in the language of the phone: 6 January. */
fun dayAndMonth(millis: Long): String =
    dayOf(millis).format(DateTimeFormatter.ofPattern("d MMMM", Locale.getDefault()))

/** The heading over what happened on [day]: Today, Yesterday, Monday within a week, 12 November. */
@Composable
fun dayLabel(day: LocalDate): String {
    val today = LocalDate.now()
    return when (day) {
        today -> stringResource(R.string.calls_today)
        today.minusDays(1) -> stringResource(R.string.calls_yesterday)
        else -> formatDay(day, today)
    }
}

/** The name of a day before yesterday. */
fun formatDay(day: LocalDate, today: LocalDate): String {
    val pattern = when {
        ChronoUnit.DAYS.between(day, today) in 0 until DAYS_IN_WEEK -> "EEEE"
        day.year == today.year -> "d MMMM"
        else -> "d MMMM yyyy"
    }
    return day.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
}
