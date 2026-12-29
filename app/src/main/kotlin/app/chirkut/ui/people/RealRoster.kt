package app.chirkut.ui.people

import app.chirkut.community.CommunityMembers
import app.chirkut.community.CommunityService
import app.chirkut.community.Role
import app.chirkut.community.Standing
import app.chirkut.community.fromBase64Url
import app.chirkut.community.toBase64Url
import app.chirkut.messaging.toHex
import app.chirkut.sample.Member
import app.chirkut.storage.CommunityRecord
import app.chirkut.storage.MemberRecord
import app.chirkut.ui.conversation.colorIndexOf
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val NO_COLOUR = 0
private val VerifiedDay = DateTimeFormatter.ofPattern("d MMM")

private fun List<MemberRecord>.idsWhere(keep: (MemberRecord) -> Boolean): List<Int> =
    indices.filter { keep(this[it]) }

/**
 * The members stored for the real community. This member is left out of [members], so
 * People and New call list the others, but is among the [admins] when an admin.
 */
class RealRoster(
    private val entries: List<MemberRecord>,
    private val viewer: CommunityRecord,
    private val service: CommunityService
) : Roster {
    private val ownKey = viewer.keys.publicKey.toBase64Url()

    override val viewerIsAdmin: Boolean get() = viewer.standingOf() == Standing.Admin

    override val founder: Int? = entries.indices.firstOrNull {
        entries[it].memberKey == viewer.home.founderKey
    }

    override val members: List<Int>
        get() = entries.idsWhere {
            it.roleOf() != Standing.Waiting && !it.marks.blocked && it.memberKey != ownKey
        }
    override val waiting: List<Int> get() = entries.idsWhere { it.roleOf() == Standing.Waiting }
    override val admins: List<Int>
        get() = entries.idsWhere { it.roleOf() == Standing.Admin && !it.marks.blocked }
    override val blocked: List<Int> get() = entries.idsWhere { it.marks.blocked }

    override fun member(id: Int): Member {
        val record = entries.getOrNull(id) ?: return Member("", "", NO_COLOUR)
        val name = record.name
        val key = record.memberKey.fromBase64Url().toHex()
        return Member(
            name = name,
            initials = name.trim().take(1).uppercase(),
            colorIndex = colorIndexOf(key),
            admin = record.roleOf() == Standing.Admin,
            verified = record.marks.verifiedOn != null,
            photo = record.profile.photo,
            confirmed = record.roleOf() != Standing.Unconfirmed,
            key = key
        )
    }

    override fun about(id: Int): String = entries.getOrNull(id)?.profile?.about.orEmpty()

    // Kept as an ISO date, shown short: 12 Nov.
    override fun verifiedOn(id: Int): String? =
        entries.getOrNull(id)?.marks?.verifiedOn?.let { LocalDate.parse(it).format(VerifiedDay) }

    override fun isAdmin(id: Int): Boolean = entries.getOrNull(id)?.roleOf() == Standing.Admin

    override fun approve(id: Int) = withKey(id) { approve(it) }

    override fun decline(id: Int) = withKey(id) { remove(it) }

    override fun unblock(id: Int) = setBlocked(id, false)

    override fun makeAdmin(id: Int) = withKey(id) { setRole(it, Role.Admin) }

    override fun apply(change: MemberChange, id: Int) {
        when (change) {
            MemberChange.Block -> setBlocked(id, true)
            MemberChange.MakeAdmin -> makeAdmin(id)
            MemberChange.RemoveAdmin -> withKey(id) { setRole(it, Role.Member) }
            MemberChange.RemoveFromCommunity -> decline(id)
        }
    }

    private fun setBlocked(id: Int, blocked: Boolean) =
        withKey(id) { memberKey -> mark(memberKey) { it.copy(blocked = blocked) } }

    private fun withKey(id: Int, change: suspend CommunityMembers.(ByteArray) -> Unit) {
        val memberKey = entries.getOrNull(id)?.memberKey?.fromBase64Url() ?: return
        service.changeMembers { change(memberKey) }
    }
}
