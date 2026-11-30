package app.chirkut.appearance

import app.chirkut.storage.ChatSkinIds
import org.junit.Assert.assertEquals
import org.junit.Test

class ChatSkinTest {
    private val river = ChatSkin.River.id
    private val mustard = ChatSkin.Mustard.id
    private val dusk = ChatSkin.Dusk.id
    private val tea = ChatSkin.TeaGarden.id

    @Test
    fun thePersonsOwnChoicesComeBeforeSharedOnes() {
        assertEquals(ChatSkin.River, skinOf(ChatSkinIds(river, dusk, tea), mustard))
        assertEquals(ChatSkin.Mustard, skinOf(ChatSkinIds(null, dusk, tea), mustard))
        assertEquals(ChatSkin.Dusk, skinOf(ChatSkinIds(null, dusk, tea), ""))
        assertEquals(ChatSkin.TeaGarden, skinOf(ChatSkinIds(null, null, tea), ""))
    }

    @Test
    fun withoutAKnownChoiceAChatLooksLikeChirkut() {
        assertEquals(ChatSkin.Chirkut, skinOf(ChatSkinIds(null, null, null), ""))
        assertEquals(ChatSkin.Chirkut, skinOf(ChatSkinIds(null, "from-a-newer-app", null), ""))
    }

    @Test
    fun choosingTheChirkutSkinHidesASharedOne() {
        assertEquals(ChatSkin.Chirkut, skinOf(ChatSkinIds(ChatSkin.Chirkut.id, dusk, tea), ""))
    }
}
