package app.chirkut.storage

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** The option one member chose in one poll. A later vote of the same member replaces it. */
@Entity(tableName = "vote", primaryKeys = ["pollId", "voterKey"])
class StoredVote(
    val pollId: String,
    val voterKey: String,
    val chatId: String,
    val option: Int,
    val at: Long
)

/** A notice with an event that this member marked Going. The row exists while Going is on. */
@Entity(tableName = "going")
class StoredGoing(@PrimaryKey val noticeId: String)

/** What members answer: their votes, their reactions, and the events this member goes to. */
@Dao
interface VoteDao {
    @Query("SELECT * FROM vote WHERE chatId = :chatId")
    fun observe(chatId: String): Flow<List<StoredVote>>

    @Upsert
    suspend fun save(vote: StoredVote)

    @Query("SELECT * FROM reaction WHERE chatId = :chatId AND emoji != ''")
    fun observeReactions(chatId: String): Flow<List<StoredReaction>>

    @Query("SELECT * FROM reaction WHERE messageId = :messageId AND memberKey = :memberKey")
    suspend fun reaction(messageId: String, memberKey: String): StoredReaction?

    @Upsert
    suspend fun save(reaction: StoredReaction)

    /** Deletes the reactions to messages that are no longer on this phone. */
    @Query("DELETE FROM reaction WHERE messageId NOT IN (SELECT id FROM message)")
    suspend fun deleteOrphanReactions()

    @Query("UPDATE vote SET chatId = :to WHERE chatId = :from")
    suspend fun moveVotes(from: String, to: String)

    @Query("SELECT noticeId FROM going")
    fun observeGoing(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addGoing(going: StoredGoing)

    @Query("DELETE FROM going WHERE noticeId = :noticeId")
    suspend fun removeGoing(noticeId: String)
}
