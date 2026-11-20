package app.chirkut.storage

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert

private const val ONLY_ROW = 0

/** The person using this phone. The table holds one row. */
@Entity(tableName = "own_profile")
data class OwnProfile(val name: String, val about: String, @PrimaryKey val id: Int = ONLY_ROW)

@Dao
interface OwnProfileDao {
    @Query("SELECT * FROM own_profile LIMIT 1")
    suspend fun get(): OwnProfile?

    @Upsert
    suspend fun save(profile: OwnProfile)
}
