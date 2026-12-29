package app.chirkut.storage

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** One setting as text. app.chirkut.settings.AppSettings turns the rows into typed values. */
@Entity(tableName = "setting")
data class StoredSetting(@PrimaryKey val name: String, val value: String)

@Dao
interface StoredSettingDao {
    @Query("SELECT * FROM setting")
    fun observeAll(): Flow<List<StoredSetting>>

    @Query("SELECT value FROM setting WHERE name = :name")
    suspend fun value(name: String): String?

    @Query("SELECT value FROM setting WHERE name = :name")
    fun observe(name: String): Flow<String?>

    @Upsert
    suspend fun save(setting: StoredSetting)
}
