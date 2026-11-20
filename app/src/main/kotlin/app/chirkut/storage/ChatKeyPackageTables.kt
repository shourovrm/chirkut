package app.chirkut.storage

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query

/** An unused key package of this phone. privateBytes never leaves the encrypted database. */
@Entity(tableName = "key_package")
class StoredKeyPackage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val publicBytes: ByteArray,
    val privateBytes: ByteArray
)

@Dao
interface KeyPackageDao {
    @Query("SELECT * FROM key_package")
    suspend fun all(): List<StoredKeyPackage>

    @Insert
    suspend fun save(keyPackage: StoredKeyPackage)

    @Query("DELETE FROM key_package WHERE publicBytes = :publicBytes")
    suspend fun delete(publicBytes: ByteArray)
}
