package app.chirkut.ui.people

import app.chirkut.community.CommunityService
import app.chirkut.community.Role
import app.chirkut.community.Standing
import app.chirkut.community.fromBase64Url
import app.chirkut.community.toBase64Url
import app.chirkut.sample.Member
import app.chirkut.storage.CommunityRecord
import app.chirkut.storage.MemberRecord

private const val NO_COLOUR = 0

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

    // The server does not say who started the community.
    override val founder: Int? = null

    override val members: List<Int>
        get() = entries.idsWhere {
            it.roleOf() != Standing.Waiting && !it.blocked && it.memberKey != ownKey
        }
    override val waiting: List<Int> get() = entries.idsWhere { it.roleOf() == Standing.Waiting }
    override val admins: List<Int>
        get() = entries.idsWhere { it.roleOf() == Standing.Admin && !it.blocked }
    override val blocked: List<Int> get() = entries.idsWhere { it.blocked }

    override fun member(id: Int): Member {
        val record = entries.getOrNull(id) ?: return Member("", "", NO_COLOUR)
        val name = record.profile.name
        return Member(
            name = name,
            initials = name.trim().take(1).uppercase(),
            colorIndex = record.memberKey.hashCode() and Int.MAX_VALUE,
            admin = record.roleOf() == Standing.Admin,
            verified = record.verifiedOn != null,
            photo = record.profile.photo
        )
    }

    override fun about(id: Int): String = entries.getOrNull(id)?.profile?.about.orEmpty()

    override fun verifiedOn(id: Int): String? = entries.getOrNull(id)?.verifiedOn

    override fun isAdmin(id: Int): Boolean = entries.getOrNull(id)?.roleOf() == Standing.Admin

    override fun approve(id: Int) = withKey(id) { service.approve(it) }

    override fun decline(id: Int) = withKey(id) { service.remove(it) }

    override fun unblock(id: Int) = withKey(id) { service.setBlocked(it, false) }

    override fun makeAdmin(id: Int) = withKey(id) { service.setRole(it, Role.Admin) }

    override fun apply(change: MemberChange, id: Int) {
        when (change) {
            MemberChange.Block -> withKey(id) { service.setBlocked(it, true) }
            MemberChange.MakeAdmin -> makeAdmin(id)
            MemberChange.RemoveAdmin -> withKey(id) { service.setRole(it, Role.Member) }
            MemberChange.RemoveFromCommunity -> decline(id)
            // Reports wait for the feature behind them.
            MemberChange.Report -> Unit
        }
    }

    private fun withKey(id: Int, action: (ByteArray) -> Unit) {
        entries.getOrNull(id)?.let { action(it.memberKey.fromBase64Url()) }
    }
}
