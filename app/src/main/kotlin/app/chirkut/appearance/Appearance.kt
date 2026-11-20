package app.chirkut.appearance

import app.chirkut.settings.LockAfter
import app.chirkut.settings.ThemeChoice

private const val ONE_MINUTE = 60_000L
private const val FIVE_MINUTES = 300_000L
private const val THIRTY_MINUTES = 1_800_000L

fun isDark(choice: ThemeChoice, systemIsDark: Boolean): Boolean = when (choice) {
    ThemeChoice.SameAsPhone -> systemIsDark
    ThemeChoice.Light -> false
    ThemeChoice.Dark -> true
}

/** How long the app stayed in the background, and whether App lock was on when it left. */
data class Away(val appLock: Boolean, val millis: Long)

fun shouldLock(away: Away, lockAfter: LockAfter): Boolean {
    if (!away.appLock) return false
    return away.millis >= lockAfter.millis()
}

private fun LockAfter.millis(): Long = when (this) {
    LockAfter.Immediately -> 0L
    LockAfter.OneMinute -> ONE_MINUTE
    LockAfter.FiveMinutes -> FIVE_MINUTES
    LockAfter.ThirtyMinutes -> THIRTY_MINUTES
}
