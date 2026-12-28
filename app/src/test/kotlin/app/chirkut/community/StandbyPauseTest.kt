package app.chirkut.community

import org.junit.Assert.assertEquals
import org.junit.Test

class StandbyPauseTest {
    @Test
    fun thePauseDoublesUpToTheLongestOne() {
        val pauses = generateSequence(3_000L) { pauseAfter(it, 20_000L) }.take(5).toList()

        assertEquals(listOf(3_000L, 6_000L, 12_000L, 20_000L, 20_000L), pauses)
    }
}
