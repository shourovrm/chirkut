package app.chirkut.storage

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Self is the chat with oneself: it stays on this phone and is sent to nobody. */
enum class ChatKind { Person, Group, Announcements, Self }

/** The choices a member can change on one chat. Zero milliseconds means messages stay. */
class ChatSettings(
    val disappearAfterMillis: Long = 0,
    val muted: Boolean = false,
    val lastReadId: String? = null
)

/**
 * One chat. groupState holds every secret of this member in the chat, so it lives only in
 * the encrypted database. An empty title means the chat has not been named yet.
 */
@Entity(tableName = "chat")
class StoredChat(
    @PrimaryKey val id: String,
    val title: String,
    val kind: ChatKind,
    val groupState: ByteArray?,
    @Embedded val settings: ChatSettings = ChatSettings()
)

class LastMessage(val lastContent: String?, val lastAt: Long?)

/**
 * [unread] counts the messages of others that come after the last one this member read.
 * [personKey] is whom a chat with one person is with.
 */
class RowFacts(
    val disappearAfterMillis: Long,
    val memberCount: Int,
    val unread: Int,
    val personKey: String?,
    val muted: Boolean
)

/** What the chat list shows of one chat. */
class ChatListRow(
    val id: String,
    val title: String,
    val kind: ChatKind,
    @Embedded val facts: RowFacts,
    @Embedded val last: LastMessage
)

@Dao
interface ChatDao : ChatPageDao {
    @Query(
        "SELECT c.id AS id, c.title AS title, c.kind AS kind, " +
            "c.disappearAfterMillis AS disappearAfterMillis, c.muted AS muted, " +
            "(SELECT memberKey FROM chat_member WHERE chatId = c.id AND c.kind = 'Person' " +
            "AND memberKey != :ownKey LIMIT 1) AS personKey, " +
            "(SELECT COUNT(*) FROM chat_member WHERE chatId = c.id) AS memberCount, " +
            "(SELECT contentJson FROM message WHERE chatId = c.id " +
            "ORDER BY sentAt DESC LIMIT 1) AS lastContent, " +
            "(SELECT MAX(sentAt) FROM message WHERE chatId = c.id) AS lastAt, " +
            "(SELECT COUNT(*) FROM message WHERE chatId = c.id AND senderKey != :ownKey " +
            "AND sentAt > COALESCE((SELECT sentAt FROM message WHERE id = c.lastReadId), 0)) " +
            "AS unread " +
            "FROM chat c ORDER BY lastAt DESC"
    )
    fun observeList(ownKey: String): Flow<List<ChatListRow>>

    @Query("SELECT * FROM chat WHERE id = :id")
    suspend fun chat(id: String): StoredChat?

    @Query("SELECT groupState FROM chat WHERE id = :id")
    suspend fun groupState(id: String): ByteArray?

    @Upsert
    suspend fun save(chat: StoredChat)

    @Query("UPDATE chat SET disappearAfterMillis = :millis WHERE id = :id")
    suspend fun setDisappear(id: String, millis: Long)

    @Query("UPDATE chat SET title = :title, kind = :kind WHERE id = :id")
    suspend fun setInfo(id: String, title: String, kind: ChatKind)

    @Query("UPDATE chat SET lastReadId = :messageId WHERE id = :id")
    suspend fun setLastRead(id: String, messageId: String)

    @Query("SELECT id FROM chat WHERE title = ''")
    suspend fun untitled(): List<String>

    @Query("SELECT id FROM chat WHERE kind = 'Announcements' LIMIT 1")
    suspend fun announcementsId(): String?

    @Query("SELECT id FROM chat WHERE kind = 'Self' LIMIT 1")
    suspend fun selfId(): String?
}
