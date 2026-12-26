package app.chirkut.storage

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

enum class CallWay { Outgoing, Incoming }

/** The other person: their member key as hex, and their name as this phone last knew it. */
data class CallWho(val memberKey: String, val name: String)

data class CallKind(val way: CallWay, val video: Boolean)

data class CallTiming(val startedAtMillis: Long, val durationSeconds: Long, val missed: Boolean)

/** One call in the history. It holds nothing but who, how, when and for how long. */
@Entity(tableName = "call_history")
data class CallHistoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @Embedded val who: CallWho,
    @Embedded val kind: CallKind,
    @Embedded val timing: CallTiming
)

@Dao
interface CallHistoryDao {
    @Query("SELECT * FROM call_history ORDER BY startedAtMillis DESC")
    fun observeAll(): Flow<List<CallHistoryEntry>>

    @Query("SELECT * FROM call_history WHERE memberKey = :memberKey ORDER BY startedAtMillis DESC")
    fun observeWith(memberKey: String): Flow<List<CallHistoryEntry>>

    @Insert
    suspend fun add(entry: CallHistoryEntry)

    @Query("UPDATE call_history SET name = :name WHERE memberKey = :memberKey AND name != :name")
    suspend fun renamePerson(memberKey: String, name: String)
}
