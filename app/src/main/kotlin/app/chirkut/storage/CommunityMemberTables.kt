package app.chirkut.storage

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import app.chirkut.community.Standing
import app.chirkut.community.toBase64Url
import app.chirkut.messaging.Contact
import app.chirkut.messaging.SealedFile
import kotlinx.coroutines.flow.Flow

/** What a member published about themselves; the token is null until they have set it. */
class MemberProfile(
    val name: String,
    val about: String,
    val deliveryToken: ByteArray?,
    val photo: SealedFile? = null
)

/**
 * A member of the community, or a person waiting to be let in. [memberKey] is the member's
 * public key as base64url; [role] is a Standing name. [verifiedOn] and [blocked] are this
 * phone's own marks and are never sent anywhere.
 */
@Entity(tableName = "community_member")
class MemberRecord(
    @PrimaryKey val memberKey: String,
    @Embedded val profile: MemberProfile,
    val role: String,
    val verifiedOn: String?,
    val blocked: Boolean
) {
    fun roleOf(): Standing = Standing.valueOf(role)
}

@Dao
interface CommunityMemberDao {
    // Rows keep the order they were first stored in, so a member's position stays put.
    @Query("SELECT * FROM community_member ORDER BY rowid")
    fun observe(): Flow<List<MemberRecord>>

    @Query("SELECT * FROM community_member ORDER BY rowid")
    suspend fun all(): List<MemberRecord>

    @Query("SELECT * FROM community_member WHERE memberKey = :memberKey")
    suspend fun byKey(memberKey: String): MemberRecord?

    @Upsert
    suspend fun saveAll(members: List<MemberRecord>)

    @Query("DELETE FROM community_member WHERE memberKey NOT IN (:keep)")
    suspend fun deleteOthers(keep: List<String>)

    @Query("DELETE FROM community_member")
    suspend fun deleteAll()

    @Query("UPDATE community_member SET blocked = :blocked WHERE memberKey = :memberKey")
    suspend fun setBlocked(memberKey: String, blocked: Boolean)

    @Query("UPDATE community_member SET verifiedOn = :date WHERE memberKey = :memberKey")
    suspend fun setVerifiedOn(memberKey: String, date: String?)
}

/** The lookup the messaging core needs: a member's key, name and delivery token. */
class CommunityContacts(private val members: CommunityMemberDao) {
    suspend fun contact(memberKey: ByteArray): Contact? {
        val profile = members.byKey(memberKey.toBase64Url())?.profile
        return profile?.deliveryToken?.let { Contact(memberKey, profile.name, it, profile.photo) }
    }
}
