package app.chirkut.storage

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import app.chirkut.community.CommunityAddress
import app.chirkut.community.Standing
import app.chirkut.community.toBase64Url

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
 * [home] is what this phone knows about the community's homes and the signed admin records.
 */
@Entity(tableName = "community")
class CommunityRecord(
    @PrimaryKey val id: String,
    val serverAddress: String,
    val name: String,
    @Embedded val keys: CommunityKeys,
    val standing: String
) {
    @Embedded
    var home: HomeState = HomeState()

    fun standingOf(): Standing = Standing.valueOf(standing)

    /** True for the member who started the community, who alone may rename it. */
    fun isFounder(): Boolean = home.founderKey == keys.publicKey.toBase64Url()

    fun withName(changed: String): CommunityRecord {
        val renamed = CommunityRecord(id, serverAddress, changed, keys, standing)
        renamed.home = home
        return renamed
    }

    fun withStanding(changed: Standing) = copy(standing = changed.name)

    fun withDeliveryToken(token: ByteArray) =
        copy(keys = CommunityKeys(keys.secret, keys.publicKey, keys.privateKey, token))

    fun withHome(changed: HomeState) = copy(home = changed)

    private fun copy(
        keys: CommunityKeys = this.keys,
        standing: String = this.standing,
        home: HomeState = this.home
    ): CommunityRecord {
        val copied = CommunityRecord(id, serverAddress, name, keys, standing)
        copied.home = home
        return copied
    }

    /** True for the id of the community, and for the one it has in the home it moved to. */
    fun isKnownAs(community: String): Boolean = community == id || community == address().community

    /** Where the community is now: the first server, or the home the phone moved to. */
    fun address(): CommunityAddress = CommunityAddress.parse(home.movedTo.orEmpty())
        ?: CommunityAddress(serverAddress, id)

    /** The backup home the admins named, while the phone does not use it. */
    fun backup(): CommunityAddress? =
        CommunityAddress.parse(home.backupAddress.orEmpty())?.takeIf { it != address() }
}

/**
 * What this phone keeps about the signed admin records and the homes. [founderKey] is the
 * first admin's public key (base64url), pinned the first time the records are seen: only
 * records that start from it are trusted after. [recordCount] is the most records seen from a
 * home that verified. [backupAddress] is the newest backup home the admins named, [movedTo]
 * the home in use once the phone left the first server, [unreachableSince] is when the home
 * stopped answering (0 when it answers) and [moveNotice] is true until the person has seen
 * that the phone moved. [deletesAt] is when a planned deletion happens (0 when none is),
 * [deletedBy] and [copyAskedBy] are member keys as base64url, the latter of an admin who waits
 * for the owner's yes to a backup. [copyHintSeen] says the person closed the suggestion to keep
 * a copy, and [gone] that the community was deleted with no backup to move to.
 */
data class HomeState(
    val founderKey: String? = null,
    @ColumnInfo(defaultValue = "0") val recordCount: Int = 0,
    val backupAddress: String? = null,
    val movedTo: String? = null,
    @ColumnInfo(defaultValue = "0") val unreachableSince: Long = 0,
    @ColumnInfo(defaultValue = "0") val moveNotice: Boolean = false,
    @ColumnInfo(defaultValue = "0") val deletesAt: Long = 0,
    val deletedBy: String? = null,
    val copyAskedBy: String? = null,
    @ColumnInfo(defaultValue = "0") val copyHintSeen: Boolean = false,
    @ColumnInfo(defaultValue = "0") val gone: Boolean = false
)

@Dao
interface CommunityDao {
    @Query("SELECT * FROM community LIMIT 1")
    suspend fun get(): CommunityRecord?

    @Upsert
    suspend fun save(record: CommunityRecord)

    @Query("DELETE FROM community")
    suspend fun delete()
}
