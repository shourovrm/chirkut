package app.chirkut.storage

import androidx.room.Dao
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

@Dao
interface GuestChatDao {
    @Query("SELECT * FROM guest_chat")
    fun observe(): Flow<List<GuestChat>>

    @Query("SELECT * FROM guest_chat")
    suspend fun all(): List<GuestChat>

    @Upsert
    suspend fun save(chat: GuestChat)

    @Query("UPDATE guest_chat SET ended = 1 WHERE guestKey = :guestKey")
    suspend fun markEnded(guestKey: String)
}
