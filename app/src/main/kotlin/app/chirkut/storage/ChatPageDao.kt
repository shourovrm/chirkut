package app.chirkut.storage

import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** What the page of a chat shows and changes: who is in it, muting it and leaving it. */
interface ChatPageDao {
    @Query("SELECT memberKey FROM chat_member WHERE chatId = :chatId")
    fun observeMembers(chatId: String): Flow<List<String>>

    @Query("UPDATE chat SET muted = :muted WHERE id = :chatId")
    suspend fun setMuted(chatId: String, muted: Boolean)

    @Query("DELETE FROM chat WHERE id = :chatId")
    suspend fun deleteChat(chatId: String)

    @Query("DELETE FROM message WHERE chatId = :chatId")
    suspend fun deleteMessages(chatId: String)

    @Query("DELETE FROM vote WHERE chatId = :chatId")
    suspend fun deleteVotes(chatId: String)

    @Query("DELETE FROM call_history WHERE memberKey = :memberKey")
    suspend fun deleteCallsWith(memberKey: String)
}
