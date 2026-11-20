package app.chirkut.call

import app.chirkut.settings.AppSettings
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
        assertEquals(RingMode.Full, ringMode(AppSettings(), noon))
    }

    @Test
    fun aCallIsSilentInQuietHoursWhenTheyAreKept() {
        assertEquals(RingMode.Silent, ringMode(quiet, night))
        assertEquals(RingMode.Silent, ringMode(quiet, earlyMorning))
        assertEquals(RingMode.Full, ringMode(quiet, noon))
    }

    @Test
    fun aCallRingsInQuietHoursWhenThePersonAllowsIt() {
        val allowed = quiet.copy(ringInQuietHours = true)

        assertEquals(RingMode.Full, ringMode(allowed, night))
    }

    @Test
    fun aCallIsSilentWhenCallNotificationsAreOff() {
        assertEquals(RingMode.Silent, ringMode(AppSettings(notifyCalls = false), noon))
    }
}
