package app.chirkut.community

import app.chirkut.storage.CommunityRecord
import app.chirkut.storage.HomeState

/**
 * Watches the home the phone uses and moves it to the backup home when the first one fails:
 * at once when the records it sends do not verify, and after three days of checks it did
 * not answer. Chats stay on the phone; what waited on the old home is lost.
 */
class HomeSwitch(private val context: CommunityContext) {
    /** Takes in a member list that arrived. Returns the community as it is stored after that. */
    suspend fun listArrived(chain: AdminChain, listedRecords: Int): CommunityRecord {
        val record = current()
        val old = record.home
        val check = checkList(chain, listedRecords, old.recordCount)
        val watch = watchHome(old.unreachableSince, now(), check)
        val verified = check == HomeCheck.Fine
        val seen = if (verified) maxOf(old.recordCount, chain.length) else old.recordCount
        val home = old.copy(
            founderKey = old.founderKey ?: chain.founder,
            recordCount = seen,
            backupAddress = chain.backup ?: old.backupAddress,
            unreachableSince = watch.unreachableSince
        )
        return keep(record, moved(home, watch))
    }

    /** The home did not answer a check. */
    suspend fun unreachable() {
        val record = current()
        val watch = watchHome(record.home.unreachableSince, now(), HomeCheck.Unreachable)
        val home = record.home.copy(unreachableSince = watch.unreachableSince)
        keep(record, moved(home, watch))
    }

    /** The home answered a check. */
    suspend fun reachable() {
        val record = current()
        keep(record, record.home.copy(unreachableSince = 0))
    }

    suspend fun dismissNotice() {
        val record = current()
        keep(record, record.home.copy(moveNotice = false))
    }

    // Moving needs a backup that the admins named, and happens once.
    private fun moved(home: HomeState, watch: HomeWatch): HomeState {
        if (!watch.switchNow || home.onBackup || home.backupAddress == null) return home
        return home.copy(onBackup = true, moveNotice = true, unreachableSince = 0, recordCount = 0)
    }

    private suspend fun keep(record: CommunityRecord, home: HomeState): CommunityRecord =
        if (home == record.home) record else context.remember(record.withHome(home))

    private fun now() = System.currentTimeMillis()

    private fun current(): CommunityRecord =
        checkNotNull(context.state.value) { "this phone is in no community" }
}
