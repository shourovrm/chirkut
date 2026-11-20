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

/** The votes cast in polls, and the events this member is going to. */
@Dao
interface VoteDao {
    @Query("SELECT * FROM vote WHERE chatId = :chatId")
    fun observe(chatId: String): Flow<List<StoredVote>>

    @Upsert
    suspend fun save(vote: StoredVote)

    @Query("SELECT noticeId FROM going")
    fun observeGoing(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addGoing(going: StoredGoing)

    @Query("DELETE FROM going WHERE noticeId = :noticeId")
    suspend fun removeGoing(noticeId: String)
}
