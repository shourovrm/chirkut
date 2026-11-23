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

/**
 * An own message goes Sending, Sent, Delivered (on every other phone), Read (seen by all).
 * A received message is Delivered until it is seen here, then Read.
 */
enum class MessageState { Sending, Sent, Delivered, Read, Failed }

// How far the furthest-behind other member of the chat has got. A member with no receipt yet
// counts as 0, so nothing passes until everyone has answered.
private const val OTHER_RECEIPTS = "FROM chat_member m LEFT JOIN receipt r " +
    "ON r.chatId = m.chatId AND r.memberKey = m.memberKey " +
    "WHERE m.chatId = :chatId AND m.memberKey != :ownKey"
private const val LEAST_RECEIVED = "SELECT MIN(COALESCE(r.receivedUpTo, 0)) $OTHER_RECEIPTS"
private const val LEAST_READ = "SELECT MIN(COALESCE(r.readUpTo, 0)) $OTHER_RECEIPTS"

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

    @Query("SELECT * FROM message WHERE id = :id")
    suspend fun byId(id: String): StoredMessage?

    /**
     * Marks what others wrote in the chat as seen on this phone. A received message stays
     * Delivered until then, which is what lets its author still take it back.
     */
    @Query(
        "UPDATE message SET state = 'Read' WHERE chatId = :chatId AND senderKey != :ownKey " +
            "AND state = 'Delivered'"
    )
    suspend fun markSeen(chatId: String, ownKey: String)

    /** Gives two ticks to the own messages that every other member's phone has received. */
    @Query(
        "UPDATE message SET state = 'Delivered' WHERE chatId = :chatId AND senderKey = :ownKey " +
            "AND state = 'Sent' AND sentAt <= ($LEAST_RECEIVED)"
    )
    suspend fun markReceivedByAll(chatId: String, ownKey: String)

    /** Marks as read the own messages that every other member has seen. */
    @Query(
        "UPDATE message SET state = 'Read' WHERE chatId = :chatId AND senderKey = :ownKey " +
            "AND state IN ('Sent', 'Delivered') AND sentAt <= ($LEAST_READ)"
    )
    suspend fun markSeenByAll(chatId: String, ownKey: String)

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
