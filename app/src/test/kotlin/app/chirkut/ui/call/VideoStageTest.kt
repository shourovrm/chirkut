package app.chirkut.ui.call

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.chirkut.call.CallPhase
import org.junit.Assert.assertEquals
import org.junit.Test

class VideoStageTest {
    @Test
    fun ourOwnCameraFillsTheScreenUntilTheCallConnects() {
        for (phase in listOf(CallPhase.Calling, CallPhase.Ringing, CallPhase.Connecting)) {
            assertEquals(VideoStage.OwnPicture, videoStage(phase, own = true, theirs = false))
        }
    }

    @Test
    fun aPersonWithoutAPictureShowsTheSkin() {
        assertEquals(VideoStage.Skin, videoStage(CallPhase.Connected, own = true, theirs = false))
        assertEquals(VideoStage.Skin, videoStage(CallPhase.Connecting, own = false, theirs = false))
    }

    @Test
    fun theirPictureFillsTheScreenOnceConnected() {
        for (phase in listOf(CallPhase.Connected, CallPhase.Reconnecting)) {
            assertEquals(VideoStage.TheirPicture, videoStage(phase, own = true, theirs = true))
        }
    }

    @Test
    fun theSmallPictureStaysInsideTheScreen() {
        val small = IntSize(96, 128)
        val screen = IntSize(400, 800)

        assertEquals(IntOffset(50, 60), keepInside(IntOffset(50, 60), small, screen))
        assertEquals(IntOffset(0, 0), keepInside(IntOffset(-20, -5), small, screen))
        assertEquals(IntOffset(304, 672), keepInside(IntOffset(900, 900), small, screen))
    }

    @Test
    fun aScreenSmallerThanThePictureKeepsItAtTheStart() {
        val place = keepInside(IntOffset(5, 5), IntSize(96, 128), IntSize(50, 50))

        assertEquals(IntOffset(0, 0), place)
    }
}
