package app.chirkut.ui.calls

import java.time.LocalDateTime
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class CallTimeFormatTest {
    private val now = LocalDateTime.of(2026, 11, 20, 14, 0)

    @Before
    fun useEnglish() {
        Locale.setDefault(Locale.ENGLISH)
    }

    @Test
    fun aCallOfTodayShowsTheTime() {
        val started = LocalDateTime.of(2026, 11, 20, 9, 12)

        assertEquals("9:12", formatCallTime(started, now, "Yesterday"))
    }

    @Test
    fun aCallOfYesterdayShowsTheWord() {
        val started = LocalDateTime.of(2026, 11, 19, 23, 50)

        assertEquals("Yesterday", formatCallTime(started, now, "Yesterday"))
    }

    @Test
    fun aCallOfThisWeekShowsTheDay() {
        val started = LocalDateTime.of(2026, 11, 16, 18, 5)

        assertEquals("Mon", formatCallTime(started, now, "Yesterday"))
    }

    @Test
    fun anOlderCallShowsTheDate() {
        val started = LocalDateTime.of(2026, 11, 12, 18, 5)

        assertEquals("12 Nov", formatCallTime(started, now, "Yesterday"))
    }

    @Test
    fun aShortCallShowsMinutesAndSeconds() {
        assertEquals("1:05", formatCallLength(65))
    }

    @Test
    fun aCallOfAnHourShowsHours() {
        assertEquals("1:02:05", formatCallLength(3725))
    }
}
