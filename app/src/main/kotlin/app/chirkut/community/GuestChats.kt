package app.chirkut.community

import app.chirkut.storage.GuestChat
import app.chirkut.storage.GuestChatDao

/** The guest chats a member made with guest passes: which are open, until when, and ending one. */
class GuestChats(private val store: GuestChatDao, private val passes: GuestPasses) {
    /**
     * Follows the server's list: a guest it lists has a chat that is open until the pass runs
     * out, and one it no longer lists has a chat that is over. A pass nobody used yet has no
     * key, so it has no chat to show.
     */
    suspend fun refresh() {
        val open = passes.guestPasses().mapNotNull { pass ->
            pass.key?.let { it.toBase64Url() to pass.endsAt }
        }.toMap()
        for ((key, endsAt) in open) store.saveGuest(GuestChat(key, endsAt, ended = false))
        for (chat in store.allGuests()) {
            if (!chat.ended && chat.guestKey !in open) store.markGuestEnded(chat.guestKey)
        }
    }

    /** Ends the guest's pass on the server, so nothing more reaches or leaves their mailbox. */
    suspend fun end(guestKey: ByteArray) {
        passes.endGuestPass(guestKey)
        store.markGuestEnded(guestKey.toBase64Url())
    }
}
