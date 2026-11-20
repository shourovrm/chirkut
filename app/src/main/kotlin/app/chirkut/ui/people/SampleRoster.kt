package app.chirkut.ui.people


import androidx.compose.runtime.mutableStateListOf
import app.chirkut.sample.Member

/**
 * Who is waiting, admin, blocked or removed in the sample community, kept in memory. A member
 * id is a position in PeopleSample.everyone. The lists are Compose state, so a screen that
 * reads them is drawn again when one changes.
 */
object SampleRoster : Roster {
    private val waitingIds = mutableStateListOf<Int>().apply { addAll(PeopleSample.waitingIds) }
    private val adminIds = mutableStateListOf<Int>().apply {
        addAll(PeopleSample.everyone.indices.filter { PeopleSample.everyone[it].admin })
    }
    private val blockedIds = mutableStateListOf<Int>()
    private val removedIds = mutableStateListOf<Int>()

    override val viewerIsAdmin: Boolean = PeopleSample.VIEWER_IS_ADMIN
    override val founder: Int? = PeopleSample.FOUNDER_ID
    override val waiting: List<Int> get() = waitingIds.toList()
    override val admins: List<Int> get() = adminIds.toList()
    override val blocked: List<Int> get() = blockedIds.toList()

    /** Everyone who is in the community: not waiting, blocked or removed. */
    override val members: List<Int>
        get() = PeopleSample.everyone.indices.filter {
            it !in waitingIds && it !in blockedIds && it !in removedIds
        }

    override fun member(id: Int): Member = PeopleSample.everyone[id]

    override fun about(id: Int): String = PeopleSample.details[id].about

    override fun verifiedOn(id: Int): String? = PeopleSample.details[id].verifiedOn

    override fun isAdmin(id: Int): Boolean = id in adminIds

    override fun approve(id: Int) {
        waitingIds.remove(id)
    }

    override fun decline(id: Int) {
        waitingIds.remove(id)
        removedIds.add(id)
    }

    override fun unblock(id: Int) {
        blockedIds.remove(id)
    }

    override fun makeAdmin(id: Int) {
        adminIds.add(id)
    }

    override fun apply(change: MemberChange, id: Int) {
        when (change) {
            MemberChange.Block -> {
                adminIds.remove(id)
                blockedIds.add(id)
            }
            MemberChange.MakeAdmin -> makeAdmin(id)
            MemberChange.RemoveAdmin -> adminIds.remove(id)
            MemberChange.RemoveFromCommunity -> {
                adminIds.remove(id)
                removedIds.add(id)
            }
            // Reports wait for the feature behind them.
            MemberChange.Report -> Unit
        }
    }
}
