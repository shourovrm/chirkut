package app.chirkut.ui.announcements

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** The date picker reports midnight UTC of the chosen day. */
fun formatDate(pickedMillis: Long): String {
    val date = Instant.ofEpochMilli(pickedMillis).atZone(ZoneOffset.UTC).toLocalDate()
    return date.format(DateTimeFormatter.ofPattern("EEE d MMM"))
}

fun formatTime(hour: Int, minute: Int): String {
    return LocalTime.of(hour, minute).format(DateTimeFormatter.ofPattern("h:mm a"))
}

fun currentTime(): String = LocalTime.now().format(DateTimeFormatter.ofPattern("H:mm"))
