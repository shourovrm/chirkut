package app.chirkut.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Test

class ZoomTest {
    private val screen = IntSize(width = 100, height = 200)

    @Test
    fun thePointUnderTheFingersStaysInPlace() {
        val zoom = Zoom().scaledBy(2f, around = Offset(10f, 20f))

        assertEquals(Zoom(2f, Offset(-10f, -20f)), zoom)
    }

    @Test
    fun aPhotoIsNeverSmallerThanTheScreen() {
        assertEquals(1f, Zoom().scaledBy(0.5f, Offset.Zero).scale)
    }

    @Test
    fun aPhotoCannotBeMovedOffTheScreen() {
        val moved = Zoom(2f).movedBy(Offset(500f, -500f)).keptWithin(screen)

        assertEquals(Offset(50f, -100f), moved.offset)
    }

    @Test
    fun aPhotoThatIsNotEnlargedStaysCentred() {
        assertEquals(Offset.Zero, Zoom().movedBy(Offset(30f, 30f)).keptWithin(screen).offset)
    }
}
