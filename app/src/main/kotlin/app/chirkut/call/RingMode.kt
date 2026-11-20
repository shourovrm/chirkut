package app.chirkut.call

import app.chirkut.settings.AppSettings
import app.chirkut.settings.UnknownCallers
import java.time.LocalTime

enum class RingMode { Full, Silent }

/**
 * Whether an incoming call makes a sound. It stays silent when Calls notifications are off,
 * during quiet hours when the person chose not to let calls ring then, and for a caller the
 * person has not chatted with when they chose silence for those.
 */
fun ringMode(settings: AppSettings, now: LocalTime, callerKnown: Boolean): RingMode {
    val quiet = settings.quietHours &&
        !settings.ringInQuietHours &&
        isWithin(now, settings.quietFrom, settings.quietUntil)
    val stranger = !callerKnown && settings.unknownCallers == UnknownCallers.Silent
    return if (quiet || stranger || !settings.notifyCalls) RingMode.Silent else RingMode.Full
}

// Quiet hours may run past midnight, such as 23:00 to 07:00.
internal fun isWithin(now: LocalTime, from: LocalTime, until: LocalTime): Boolean =
    if (from <= until) now >= from && now < until else now >= from || now < until
