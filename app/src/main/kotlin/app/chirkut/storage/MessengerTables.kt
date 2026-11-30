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

/** An item that was decrypted and waits to be handled. Its row goes once it has been. */
@Entity(tableName = "inbox")
class StoredItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chatId: String,
    val senderKey: String,
    val receivedAt: Long,
    val content: ByteArray
)

/** What only the Messenger's own work needs: unused key packages, and items to handle. */
@Dao
interface MessengerDao {
    @Query("SELECT * FROM key_package")
    suspend fun keyPackages(): List<StoredKeyPackage>

    @Insert
    suspend fun save(keyPackage: StoredKeyPackage)

    @Query("DELETE FROM key_package WHERE publicBytes = :publicBytes")
    suspend fun deleteKeyPackage(publicBytes: ByteArray)

    @Query("SELECT * FROM inbox ORDER BY id")
    suspend fun inbox(): List<StoredItem>

    @Insert
    suspend fun save(item: StoredItem)

    @Query("DELETE FROM inbox WHERE id IN (:ids)")
    suspend fun deleteItems(ids: List<Long>)
}
