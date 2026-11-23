package app.chirkut.community

import android.util.Log
import app.chirkut.storage.MemberProfile
import app.chirkut.storage.MemberRecord

private const val LOG_TAG = "MemberMapper"
private const val SHORT_KEY_CHARS = 6

/** A member as the server lists them: key, sealed profile and how they stand. */
class SealedMember(val key: ByteArray, val sealed: ByteArray, val standing: Standing)

/** Opens the sealed profiles and keeps what this phone marked on each member before. */
class MemberMapper(private val secret: ByteArray, private val previous: Map<String, MemberRecord>) {
    fun map(member: SealedMember): MemberRecord {
        val memberKey = member.key.toBase64Url()
        val before = previous[memberKey]
        return MemberRecord(
            memberKey,
            profileOf(member.sealed, memberKey),
            member.standing.name,
            before?.verifiedOn,
            before?.blocked ?: false
        )
    }

    // A profile that does not open under the secret still leaves the member on the list.
    private fun profileOf(sealed: ByteArray, memberKey: String): MemberProfile = try {
        val profile = openProfile(sealed, secret)
        MemberProfile(profile.name, profile.about, profile.deliveryToken, profile.photo)
    } catch (unreadable: IllegalArgumentException) {
        Log.w(LOG_TAG, "A profile could not be opened", unreadable)
        MemberProfile(memberKey.take(SHORT_KEY_CHARS), "", null)
    }
}

/** Everyone the server listed, those waiting included, in the form the mapper reads. */
internal fun MemberList.sealed(): List<SealedMember> {
    val listed = members.map { SealedMember(it.key, it.profile, it.role.standing()) }
    val waiting = waiting.map { SealedMember(it.key, it.profile, Standing.Waiting) }
    return listed + waiting
}

private fun Role.standing() = if (this == Role.Admin) Standing.Admin else Standing.Member
