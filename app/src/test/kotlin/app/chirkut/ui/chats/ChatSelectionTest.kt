package app.chirkut.ui.chats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatSelectionTest {
    @Test
    fun aSecondTapUnselectsAndTheLastOneEndsTheSelection() {
        val selection = ChatSelection()

        selection.toggle("a")
        selection.toggle("b")
        selection.toggle("a")
        assertEquals(setOf("b"), selection.ids)
        assertTrue(selection.active)

        selection.toggle("b")
        assertFalse(selection.active)
    }

    @Test
    fun removedChatsLeaveTheRestSelected() {
        val selection = ChatSelection()
        listOf("a", "b", "c").forEach(selection::toggle)

        selection.remove(listOf("a", "c"))
        assertEquals(setOf("b"), selection.ids)

        selection.clear()
        assertFalse(selection.active)
    }
}
