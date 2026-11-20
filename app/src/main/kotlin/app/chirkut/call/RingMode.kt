package app.chirkut.call

import app.chirkut.settings.AppSettings
import java.time.LocalTime

enum class RingMode { Full, Silent }

/**
 * Whether an incoming call makes a sound. It stays silent when Calls notifications are off,
 * and during quiet hours when the person chose not to let calls ring then.
 */
fun ringMode(settings: AppSettings, now: LocalTime): RingMode {
    val quiet = settings.quietHours &&
        !settings.ringInQuietHours &&
        isWithin(now, settings.quietFrom, settings.quietUntil)
    return if (quiet || !settings.notifyCalls) RingMode.Silent else RingMode.Full
}

// Quiet hours may run past midnight, such as 23:00 to 07:00.
internal fun isWithin(now: LocalTime, from: LocalTime, until: LocalTime): Boolean =
    if (from <= until) now >= from && now < until else now >= from || now < until
