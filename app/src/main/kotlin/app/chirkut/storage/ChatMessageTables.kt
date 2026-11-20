package app.chirkut.storage

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

enum class MessageState { Sending, Sent, Delivered, Read, Failed }

/** What a message holds: the sender's clock, the kind and the content JSON of docs/messaging.md. */
class StoredBody(val sentAt: Long, val kind: String, val contentJson: String)

/** One message. id is the content's own id, so a message that arrives twice is kept once. */
@Entity(tableName = "message", indices = [Index("chatId")])
class StoredMessage(
    @PrimaryKey val id: String,
    val chatId: String,
    val senderKey: String,
    @Embedded val body: StoredBody,
    val state: MessageState
)

@Dao
interface MessageDao {
    @Query("SELECT * FROM message WHERE chatId = :chatId ORDER BY sentAt")
    fun observe(chatId: String): Flow<List<StoredMessage>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(message: StoredMessage)

    @Query("UPDATE message SET state = :state WHERE id = :id")
    suspend fun setState(id: String, state: MessageState)

    @Query("DELETE FROM message WHERE id = :id")
    suspend fun delete(id: String)

    /** Marks the sender's messages up to and including upTo as read. */
    @Query(
        "UPDATE message SET state = 'Read' WHERE chatId = :chatId AND senderKey = :senderKey " +
            "AND state IN ('Sent', 'Delivered') " +
            "AND sentAt <= (SELECT sentAt FROM message WHERE id = :upTo)"
    )
    suspend fun markRead(chatId: String, senderKey: String, upTo: String)

    @Query(
        "SELECT * FROM message WHERE chatId = :chatId AND senderKey != :ownKey " +
            "ORDER BY sentAt DESC LIMIT 1"
    )
    suspend fun latestFromOthers(chatId: String, ownKey: String): StoredMessage?

    /** Deletes the messages of every chat whose disappear time has passed. */
    @Query(
        "DELETE FROM message WHERE EXISTS (SELECT 1 FROM chat WHERE chat.id = message.chatId " +
            "AND chat.disappearAfterMillis > 0 " +
            "AND message.sentAt < :nowMillis - chat.disappearAfterMillis)"
    )
    suspend fun deleteExpired(nowMillis: Long)
}
