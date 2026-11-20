package app.chirkut.ui.people

import androidx.compose.runtime.mutableStateListOf

/**
 * Who is waiting, admin, blocked or removed in the sample community, kept in memory. A member
 * id is a position in PeopleSample.everyone. The lists are Compose state, so a screen that
 * reads them is drawn again when one changes.
 */
object CommunityRoster {
    private val waitingIds = mutableStateListOf<Int>().apply { addAll(PeopleSample.waitingIds) }
    private val adminIds = mutableStateListOf<Int>().apply {
        addAll(PeopleSample.everyone.indices.filter { PeopleSample.everyone[it].admin })
    }
    private val blockedIds = mutableStateListOf<Int>()
    private val removedIds = mutableStateListOf<Int>()

    val waiting: List<Int> get() = waitingIds.toList()
    val admins: List<Int> get() = adminIds.toList()
    val blocked: List<Int> get() = blockedIds.toList()

    /** Everyone who is in the community: not waiting, blocked or removed. */
    val members: List<Int>
        get() = PeopleSample.everyone.indices.filter {
            it !in waitingIds && it !in blockedIds && it !in removedIds
        }

    fun isAdmin(id: Int): Boolean = id in adminIds

    fun approve(id: Int) {
        waitingIds.remove(id)
    }

    fun decline(id: Int) {
        waitingIds.remove(id)
        removedIds.add(id)
    }

    fun unblock(id: Int) {
        blockedIds.remove(id)
    }

    fun makeAdmin(id: Int) {
        adminIds.add(id)
    }

    /** Applies a step the person confirmed on a member's profile. */
    fun apply(change: MemberChange, id: Int) {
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
            // Reports wait for the community server.
            MemberChange.Report -> Unit
        }
    }
}
