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

/** Why a call made from this phone was not taken, where that is known. */
enum class CallFailure { NoAnswer, NotReached }

data class CallTiming(val startedAtMillis: Long, val durationSeconds: Long, val missed: Boolean)

/**
 * One call in the history. It holds nothing but who, how, when and for how long. [failure] is
 * null for a call that was taken, a call to this phone, and a call of an older version. [seen]
 * is false for a missed call until the person has looked at it.
 */
@Entity(tableName = "call_history")
data class CallHistoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @Embedded val who: CallWho,
    @Embedded val kind: CallKind,
    @Embedded val timing: CallTiming,
    val failure: CallFailure? = null,
    val seen: Boolean = !timing.missed
)

@Dao
interface CallHistoryDao {
    @Query("SELECT * FROM call_history ORDER BY startedAtMillis DESC")
    fun observeAll(): Flow<List<CallHistoryEntry>>

    @Query("SELECT * FROM call_history WHERE memberKey = :memberKey ORDER BY startedAtMillis DESC")
    fun observeWith(memberKey: String): Flow<List<CallHistoryEntry>>

    @Query("UPDATE call_history SET seen = 1 WHERE memberKey = :memberKey AND seen = 0")
    suspend fun markSeen(memberKey: String)

    @Insert
    suspend fun add(entry: CallHistoryEntry)

    @Query("UPDATE call_history SET name = :name WHERE memberKey = :memberKey AND name != :name")
    suspend fun renamePerson(memberKey: String, name: String)
}
