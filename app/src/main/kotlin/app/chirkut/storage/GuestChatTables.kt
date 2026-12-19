package app.chirkut.storage

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * A person with no community this member lent a mailbox to. [guestKey] is their public key as
 * base64url, [endsAt] when the pass runs out (the server's clock, in milliseconds), and
 * [ended] whether the chat is over, by running out or by End guest chat.
 */
@Entity(tableName = "guest_chat")
class GuestChat(@PrimaryKey val guestKey: String, val endsAt: Long, val ended: Boolean)

/** The guest chats' queries, which CommunityMemberDao adds to the people of the community. */
interface GuestChatDao {
    @Query("SELECT * FROM guest_chat")
    fun observeGuests(): Flow<List<GuestChat>>

    @Query("SELECT * FROM guest_chat")
    suspend fun allGuests(): List<GuestChat>

    @Upsert
    suspend fun saveGuest(chat: GuestChat)

    @Query("UPDATE guest_chat SET ended = 1 WHERE guestKey = :guestKey")
    suspend fun markGuestEnded(guestKey: String)
}
