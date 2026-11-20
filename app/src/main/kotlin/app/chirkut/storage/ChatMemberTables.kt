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

    @Query(
        "SELECT m.chatId FROM chat_member m JOIN chat c ON c.id = m.chatId " +
            "WHERE c.kind = 'Person' AND m.memberKey = :memberKey LIMIT 1"
    )
    abstract suspend fun personChatWith(memberKey: String): String?

    @Transaction
    open suspend fun replace(chatId: String, memberKeys: List<String>) {
        clear(chatId)
        insert(memberKeys.map { StoredChatMember(chatId, it) })
    }
}
