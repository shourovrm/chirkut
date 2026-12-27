package app.chirkut.ui.call

import app.chirkut.call.CallState
import java.util.Locale

private const val SECONDS_PER_MINUTE = 60L
private const val MINUTES_PER_HOUR = 60L

/**
 * The state of a running call, as a call screen shows it. [own] is our own picture; without
 * it, as in the test call, nobody's picture is drawn.
 */
fun CallState.toStatus(lowData: Boolean, own: VideoFeed? = null) = CallStatus(
    elapsed = formatElapsed(elapsedSeconds),
    lowData = lowData,
    phase = phase,
    switches = CallSwitches(muted, sound),
    people = others.map { person ->
        val feed = own?.let { VideoFeed(person.video, it.egl) }
        val voice = Voice(person.muted, person.speaking)
        OnCall(person.person.toParty(), person.connection.phase, feed, voice)
    },
    own = own,
    weak = weak
)

/** 04:12, or 1:04:12 once an hour has passed. */
fun formatElapsed(totalSeconds: Long): String {
    val seconds = totalSeconds % SECONDS_PER_MINUTE
    val totalMinutes = totalSeconds / SECONDS_PER_MINUTE
    val minutes = totalMinutes % MINUTES_PER_HOUR
    val hours = totalMinutes / MINUTES_PER_HOUR
    val locale = Locale.getDefault()
    if (hours == 0L) return String.format(locale, "%02d:%02d", minutes, seconds)
    return String.format(locale, "%d:%02d:%02d", hours, minutes, seconds)
}
