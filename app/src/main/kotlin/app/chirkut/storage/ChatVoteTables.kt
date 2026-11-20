package app.chirkut.storage

import androidx.room.Dao
import androidx.room.Entity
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

@Dao
interface VoteDao {
    @Query("SELECT * FROM vote WHERE chatId = :chatId")
    fun observe(chatId: String): Flow<List<StoredVote>>

    @Upsert
    suspend fun save(vote: StoredVote)
}
