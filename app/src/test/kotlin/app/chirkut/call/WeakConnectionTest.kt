package app.chirkut.call

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val FAST = 80.0
private const val SLOW = 900.0
private const val SECONDS = 10

class WeakConnectionTest {
    @Test
    fun aConnectionWithoutLossIsNotWeak() {
        assertFalse(afterSeconds { LiveStats(arrivals = Arrivals(it * 50L)) })
    }

    @Test
    fun losingATenthOfThePacketsIsWeak() {
        assertTrue(afterSeconds { LiveStats(arrivals = Arrivals(it * 45L, lost = it * 5L)) })
    }

    @Test
    fun aRoundTripThatStaysSlowIsWeak() {
        assertTrue(afterSeconds { LiveStats(roundTripMillis = SLOW) })
    }

    @Test
    fun oneSlowRoundTripIsNotWeak() {
        assertFalse(afterSeconds { LiveStats(roundTripMillis = if (it == SECONDS) SLOW else FAST) })
    }

    @Test
    fun numbersThatStartAgainAreNotALoss() {
        val before = LiveStats(arrivals = Arrivals(received = 500L, lost = 40L))

        assertFalse(afterSeconds { if (it < SECONDS) before else LiveStats() })
    }

    private fun afterSeconds(stats: (second: Int) -> LiveStats): Boolean {
        val connection = WeakConnection()
        var weak = false
        for (second in 1..SECONDS) weak = connection.isWeakAfter(stats(second))
        return weak
    }
}
