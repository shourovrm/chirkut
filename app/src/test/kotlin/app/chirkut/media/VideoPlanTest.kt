package app.chirkut.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val MEGABYTE = 1024 * 1024L
private const val SECOND = 1000L

class VideoPlanTest {
    @Test
    fun aVideoThatFitsIsLeftAlone() {
        assertNull(planVideo(SEND_LIMIT_BYTES, 500 * SECOND))
    }

    @Test
    fun aBigVideoOfAMinuteOrLessBecomes720p() {
        val plan = requireNotNull(planVideo(100 * MEGABYTE, 60 * SECOND))
        assertEquals(VideoSize.P720, plan.size)
        assertFalse(plan.cut)
        assertEquals(60 * SECOND, plan.keptMillis)
    }

    @Test
    fun aLongerBigVideoBecomes480p() {
        val plan = requireNotNull(planVideo(100 * MEGABYTE, 61 * SECOND))
        assertEquals(VideoSize.P480, plan.size)
        assertFalse(plan.cut)
    }

    @Test
    fun aVideoThatStillWouldNotFitIsCutByTime() {
        val plan = requireNotNull(planVideo(900 * MEGABYTE, 3600 * SECOND))
        val bitsPerSecond = VideoSize.P480.videoBitrate + AUDIO_BITRATE
        val bytes = plan.keptMillis * bitsPerSecond / 8 / SECOND
        assertTrue(plan.cut)
        assertTrue(bytes <= 29.9 * MEGABYTE)
    }

    @Test
    fun cuttingAgainKeepsLessAndStaysCut() {
        val plan = requireNotNull(planVideo(900 * MEGABYTE, 3600 * SECOND))
        val shorter = plan.shorter()
        assertTrue(shorter.keptMillis < plan.keptMillis)
        assertTrue(shorter.cut)
    }
}
