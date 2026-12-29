package app.chirkut.ui.people

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import app.chirkut.community.CommunityService
import app.chirkut.sample.Member
import app.chirkut.ui.start.rememberCommunityService

/**
 * Who is in the community, as the people screens see them. A member is an id: its position
 * in the list the roster was made from, so ids are good for as long as the screen shows
 * that list.
 */
interface Roster {
    val viewerIsAdmin: Boolean

    /** The member who started the community, when it is known. */
    val founder: Int?
    val members: List<Int>
    val waiting: List<Int>
    val admins: List<Int>
    val blocked: List<Int>

    fun member(id: Int): Member

    fun about(id: Int): String

    fun verifiedOn(id: Int): String?

    fun isAdmin(id: Int): Boolean

    fun approve(id: Int)

    /** Declines a person who waits. */
    fun decline(id: Int)

    fun unblock(id: Int)

    fun makeAdmin(id: Int)

    /** Applies a step the person confirmed on a member's profile. */
    fun apply(change: MemberChange, id: Int)
}

/** The id of the member with this key, as hex, or null when they are not in the community. */
fun Roster.idOf(memberKey: String): Int? =
    (members + blocked).firstOrNull { member(it).key == memberKey }

/** The roster of a phone in no community: nobody is in it, so nobody can be changed. */
object EmptyRoster : Roster {
    override val viewerIsAdmin: Boolean = false
    override val founder: Int? = null
    override val members: List<Int> = emptyList()
    override val waiting: List<Int> = emptyList()
    override val admins: List<Int> = emptyList()
    override val blocked: List<Int> = emptyList()

    override fun member(id: Int): Member = noMember(id)

    override fun about(id: Int): String = noMember(id)

    override fun verifiedOn(id: Int): String? = noMember(id)

    override fun isAdmin(id: Int): Boolean = noMember(id)

    override fun approve(id: Int) {
        noMember(id)
    }

    override fun decline(id: Int) {
        noMember(id)
    }

    override fun unblock(id: Int) {
        noMember(id)
    }

    override fun makeAdmin(id: Int) {
        noMember(id)
    }

    override fun apply(change: MemberChange, id: Int) {
        noMember(id)
    }

    private fun noMember(id: Int): Nothing = error("member $id is not in a community of this phone")
}

/** The roster of the community of [service], or the empty roster when this phone is in none. */
@Composable
fun rememberRoster(service: CommunityService = rememberCommunityService()): Roster {
    val community by service.community.collectAsState()
    val records by service.memberRecords.collectAsState(initial = emptyList())
    ShowFailures(service)
    val current = community ?: return EmptyRoster
    return RealRoster(records, current, service)
}

@Composable
private fun ShowFailures(service: CommunityService) {
    val context = LocalContext.current
    LaunchedEffect(service) {
        service.failures.collect {
            Toast.makeText(context, it.message, Toast.LENGTH_LONG).show()
        }
    }
}
