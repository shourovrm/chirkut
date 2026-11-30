package app.chirkut.storage

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

/** One member of one chat. memberKey is the member's public key as hex. */
@Entity(tableName = "chat_member", primaryKeys = ["chatId", "memberKey"])
class StoredChatMember(val chatId: String, val memberKey: String)

/**
 * How far one member of a chat has got with this member's messages: the sentAt of the newest
 * one their phone received, and of the newest one they have seen.
 */
@Entity(tableName = "receipt", primaryKeys = ["chatId", "memberKey"])
class StoredReceipt(
    val chatId: String,
    val memberKey: String,
    val receivedUpTo: Long,
    val readUpTo: Long
)

@Dao
abstract class ChatMemberDao {
    @Query("SELECT memberKey FROM chat_member WHERE chatId = :chatId")
    abstract suspend fun keys(chatId: String): List<String>

    @Query("DELETE FROM chat_member WHERE chatId = :chatId")
    abstract suspend fun clear(chatId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insert(members: List<StoredChatMember>)

    // When two chats with the person exist (both phones started one at the same moment), both
    // phones pick the same: the one with the latest message, else the smaller id. A chat the
    // person just started has no title or kind yet, and starting another would make a second.
    @Query(
        "SELECT m.chatId FROM chat_member m JOIN chat c ON c.id = m.chatId " +
            "WHERE m.memberKey = :memberKey AND (c.kind = 'Person' OR (c.title = '' " +
            "AND (SELECT COUNT(*) FROM chat_member WHERE chatId = c.id) = 2)) " +
            "ORDER BY (SELECT MAX(sentAt) FROM message WHERE chatId = c.id) DESC, c.id LIMIT 1"
    )
    abstract suspend fun personChatWith(memberKey: String): String?

    @Query(
        "SELECT m.memberKey FROM chat_member m JOIN chat c ON c.id = m.chatId " +
            "WHERE c.kind = 'Person' AND m.memberKey != :ownKey " +
            "GROUP BY m.memberKey HAVING COUNT(*) > 1"
    )
    abstract suspend fun peopleWithSeveralChats(ownKey: String): List<String>

    // Not those with another disappear time: messages that move could be deleted too early.
    @Query(
        "SELECT c.id FROM chat c JOIN chat_member m ON m.chatId = c.id " +
            "WHERE c.kind = 'Person' AND m.memberKey = :memberKey AND c.id != :mainId " +
            "AND c.disappearAfterMillis = " +
            "(SELECT disappearAfterMillis FROM chat WHERE id = :mainId)"
    )
    abstract suspend fun chatsToJoin(mainId: String, memberKey: String): List<String>

    @Query("UPDATE message SET chatId = :to WHERE chatId = :from")
    abstract suspend fun moveMessages(from: String, to: String)

    @Query(
        "INSERT INTO receipt (chatId, memberKey, receivedUpTo, readUpTo) " +
            "VALUES (:chatId, :memberKey, :upTo, 0) ON CONFLICT (chatId, memberKey) " +
            "DO UPDATE SET receivedUpTo = MAX(receivedUpTo, excluded.receivedUpTo)"
    )
    abstract suspend fun received(chatId: String, memberKey: String, upTo: Long)

    // A seen message was received too.
    @Query(
        "INSERT INTO receipt (chatId, memberKey, receivedUpTo, readUpTo) " +
            "VALUES (:chatId, :memberKey, :upTo, :upTo) ON CONFLICT (chatId, memberKey) " +
            "DO UPDATE SET receivedUpTo = MAX(receivedUpTo, excluded.receivedUpTo), " +
            "readUpTo = MAX(readUpTo, excluded.readUpTo)"
    )
    abstract suspend fun read(chatId: String, memberKey: String, upTo: Long)

    @Query("SELECT * FROM receipt WHERE chatId = :chatId")
    abstract suspend fun receipts(chatId: String): List<StoredReceipt>

    @Transaction
    open suspend fun replace(chatId: String, memberKeys: List<String>) {
        clear(chatId)
        insert(memberKeys.map { StoredChatMember(chatId, it) })
    }
}
