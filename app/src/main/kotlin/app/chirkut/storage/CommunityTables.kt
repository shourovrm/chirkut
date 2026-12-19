package app.chirkut.storage

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import app.chirkut.community.Standing

/**
 * The secrets this phone holds for one community. They stay in the encrypted database:
 * [secret] opens every member's profile, [privateKey] signs requests, and [deliveryToken]
 * is what this member gave to contacts.
 */
class CommunityKeys(
    val secret: ByteArray,
    val publicKey: ByteArray,
    val privateKey: ByteArray,
    val deliveryToken: ByteArray
)

/**
 * The community this phone belongs to. [standing] is a Standing name: Waiting until an
 * admin has let this member in and the phone has published its token and key packages.
 * [founderKey] is the first admin's public key (base64url), pinned the first time the signed
 * admin records are seen: only records that start from that key are trusted after.
 */
@Entity(tableName = "community")
class CommunityRecord(
    @PrimaryKey val id: String,
    val serverAddress: String,
    val name: String,
    @Embedded val keys: CommunityKeys,
    val standing: String,
    val founderKey: String? = null
) {
    fun standingOf(): Standing = Standing.valueOf(standing)

    fun withStanding(changed: Standing) =
        CommunityRecord(id, serverAddress, name, keys, changed.name, founderKey)

    fun withDeliveryToken(token: ByteArray) = CommunityRecord(
        id,
        serverAddress,
        name,
        CommunityKeys(keys.secret, keys.publicKey, keys.privateKey, token),
        standing,
        founderKey
    )

    fun withFounder(key: String) = CommunityRecord(id, serverAddress, name, keys, standing, key)
}

@Dao
interface CommunityDao {
    @Query("SELECT * FROM community LIMIT 1")
    suspend fun get(): CommunityRecord?

    @Upsert
    suspend fun save(record: CommunityRecord)

    @Query("DELETE FROM community")
    suspend fun delete()
}
