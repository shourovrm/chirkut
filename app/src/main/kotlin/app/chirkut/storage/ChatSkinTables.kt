package app.chirkut.storage

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * The skins chosen for one chat, as ids of appearance.ChatSkin. Everyone in the chat sees
 * [shared]; [own] replaces it on this phone only.
 */
@Entity(tableName = "chat_skin")
class StoredChatSkin(@PrimaryKey val chatId: String, val shared: String?, val own: String?)

/** What decides the skin of a chat. community is the shared skin of the announcements chat. */
data class ChatSkinIds(val own: String?, val shared: String?, val community: String?)

private const val COMMUNITY_SKIN = "SELECT s.shared FROM chat_skin s " +
    "JOIN chat c ON c.id = s.chatId WHERE c.kind = 'Announcements' LIMIT 1"

@Dao
interface ChatSkinDao {
    @Query(
        "SELECT (SELECT own FROM chat_skin WHERE chatId = :chatId) AS own, " +
            "(SELECT shared FROM chat_skin WHERE chatId = :chatId) AS shared, " +
            "($COMMUNITY_SKIN) AS community"
    )
    fun observe(chatId: String): Flow<ChatSkinIds>

    @Query(COMMUNITY_SKIN)
    fun observeCommunity(): Flow<String?>

    @Query("SELECT shared FROM chat_skin WHERE chatId = :chatId")
    suspend fun shared(chatId: String): String?

    @Query(
        "INSERT INTO chat_skin (chatId, shared, own) VALUES (:chatId, :skin, NULL) " +
            "ON CONFLICT (chatId) DO UPDATE SET shared = excluded.shared"
    )
    suspend fun setShared(chatId: String, skin: String)

    @Query(
        "INSERT INTO chat_skin (chatId, shared, own) VALUES (:chatId, NULL, :skin) " +
            "ON CONFLICT (chatId) DO UPDATE SET own = excluded.own"
    )
    suspend fun setOwn(chatId: String, skin: String?)
}
