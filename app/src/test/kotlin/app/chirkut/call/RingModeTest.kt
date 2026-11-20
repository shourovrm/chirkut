package app.chirkut.call

import app.chirkut.settings.AppSettings
import app.chirkut.settings.UnknownCallers
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class RingModeTest {
    private val night = LocalTime.of(23, 30)
    private val noon = LocalTime.of(12, 0)
    private val earlyMorning = LocalTime.of(5, 0)
    private val quiet = AppSettings(quietHours = true, ringInQuietHours = false)

    @Test
    fun aCallRingsByDefault() {
        assertEquals(RingMode.Full, ringMode(AppSettings(), noon, callerKnown = true))
    }

    @Test
    fun aCallIsSilentInQuietHoursWhenTheyAreKept() {
        assertEquals(RingMode.Silent, ringMode(quiet, night, callerKnown = true))
        assertEquals(RingMode.Silent, ringMode(quiet, earlyMorning, callerKnown = true))
        assertEquals(RingMode.Full, ringMode(quiet, noon, callerKnown = true))
    }

    @Test
    fun aCallRingsInQuietHoursWhenThePersonAllowsIt() {
        val allowed = quiet.copy(ringInQuietHours = true)

        assertEquals(RingMode.Full, ringMode(allowed, night, callerKnown = true))
    }

    @Test
    fun aCallIsSilentWhenCallNotificationsAreOff() {
        val off = AppSettings(notifyCalls = false)

        assertEquals(RingMode.Silent, ringMode(off, noon, callerKnown = true))
    }

    @Test
    fun aCallFromAStrangerIsSilentWhenThePersonChoseThat() {
        val silent = AppSettings(unknownCallers = UnknownCallers.Silent)

        assertEquals(RingMode.Silent, ringMode(silent, noon, callerKnown = false))
        assertEquals(RingMode.Full, ringMode(silent, noon, callerKnown = true))
        assertEquals(RingMode.Full, ringMode(AppSettings(), noon, callerKnown = false))
    }
}
