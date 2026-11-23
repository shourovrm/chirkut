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

@Dao
abstract class ChatMemberDao {
    @Query("SELECT memberKey FROM chat_member WHERE chatId = :chatId")
    abstract suspend fun keys(chatId: String): List<String>

    @Query("DELETE FROM chat_member WHERE chatId = :chatId")
    abstract suspend fun clear(chatId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insert(members: List<StoredChatMember>)

    // When two chats with the person exist (both phones started one at the same moment), both
    // phones pick the same: the one with the latest message, else the smaller id.
    @Query(
        "SELECT m.chatId FROM chat_member m JOIN chat c ON c.id = m.chatId " +
            "WHERE c.kind = 'Person' AND m.memberKey = :memberKey " +
            "ORDER BY (SELECT MAX(sentAt) FROM message WHERE chatId = c.id) DESC, c.id LIMIT 1"
    )
    abstract suspend fun personChatWith(memberKey: String): String?

    @Transaction
    open suspend fun replace(chatId: String, memberKeys: List<String>) {
        clear(chatId)
        insert(memberKeys.map { StoredChatMember(chatId, it) })
    }
}
