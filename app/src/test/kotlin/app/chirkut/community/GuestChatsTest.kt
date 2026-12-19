package app.chirkut.community

import app.chirkut.storage.GuestChat
import app.chirkut.storage.GuestChatDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val ENDS_AT = 1_800_000_000_000L

private class FakeStore : GuestChatDao {
    val chats = mutableMapOf<String, GuestChat>()

    override fun observeGuests(): Flow<List<GuestChat>> = flowOf(chats.values.toList())

    override suspend fun allGuests(): List<GuestChat> = chats.values.toList()

    override suspend fun saveGuest(chat: GuestChat) {
        chats[chat.guestKey] = chat
    }

    override suspend fun markGuestEnded(guestKey: String) {
        chats[guestKey]?.let { chats[guestKey] = GuestChat(guestKey, it.endsAt, ended = true) }
    }
}

private class FakePasses(var listed: List<ListedGuest> = emptyList()) : GuestPasses {
    val ended = mutableListOf<String>()

    override suspend fun newGuestPass(lifetime: GuestLifetime) = NewGuestPass("pass", ENDS_AT)

    override suspend fun guestPasses(): List<ListedGuest> = listed

    override suspend fun endGuestPass(guestKey: ByteArray) {
        ended += guestKey.toBase64Url()
    }

    override suspend fun redeemGuestPass(pass: String, deliveryTokenHash: ByteArray) = Unit
}

class GuestChatsTest {
    private val guest = ByteArray(32) { 7 }
    private val guestKey = guest.toBase64Url()
    private val store = FakeStore()
    private val passes = FakePasses()

    @Test
    fun endingAGuestChatCallsTheServerAndMarksTheChatEnded() = runBlocking {
        store.saveGuest(GuestChat(guestKey, ENDS_AT, ended = false))

        GuestChats(store, passes).end(guest)

        assertEquals(listOf(guestKey), passes.ended)
        assertTrue(store.chats.getValue(guestKey).ended)
    }

    @Test
    fun aGuestTheServerListsHasAnOpenChatUntilTheEndDate() = runBlocking {
        passes.listed = listOf(ListedGuest(guest, ENDS_AT), ListedGuest(null, ENDS_AT))

        GuestChats(store, passes).refresh()

        val chat = store.chats.getValue(guestKey)
        assertEquals(ENDS_AT, chat.endsAt)
        assertFalse(chat.ended)
        assertEquals(1, store.chats.size)
    }

    @Test
    fun aPassTheServerNoLongerListsIsOver() = runBlocking {
        store.saveGuest(GuestChat(guestKey, ENDS_AT, ended = false))

        GuestChats(store, passes).refresh()

        assertTrue(store.chats.getValue(guestKey).ended)
    }
}
