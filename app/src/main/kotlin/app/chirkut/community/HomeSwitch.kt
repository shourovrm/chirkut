package app.chirkut.community

import app.chirkut.storage.CommunityRecord

private const val NOT_FOUND = 404
private const val GONE = 410

/**
 * Watches the home the phone uses and moves it to the backup home when that one fails: at once
 * when the records it sends do not verify or it deleted the community, and after a while when
 * it does not know the community or does not answer. Chats stay on the phone; what waited on
 * the old home is lost.
 */
class HomeSwitch(private val context: CommunityContext) {
    /** Asks for the member list, the one answer that tells whether the community is there. */
    suspend fun memberList(): MemberList = try {
        context.serverFor(current()).members()
    } catch (refused: ServerException) {
        if (refused.status == GONE) noted(HomeCheck.Deleted)
        if (refused.status == NOT_FOUND) noted(HomeCheck.Missing)
        throw refused
    }

    /** Takes in a member list that arrived. Returns the community as it is stored after that. */
    suspend fun listArrived(chain: AdminChain, list: MemberList): CommunityRecord {
        val record = current()
        val old = record.home
        val check = checkList(chain, list.records.size, old.recordCount)
        val verified = check == HomeCheck.Fine
        val seen = if (verified) maxOf(old.recordCount, chain.length) else old.recordCount
        val listed = old.copy(
            founderKey = old.founderKey ?: chain.founder,
            recordCount = seen,
            backupAddress = chain.backup ?: old.backupAddress,
            deletesAt = list.plans.deletesAt,
            deletedBy = list.plans.deletedBy,
            copyAskedBy = list.plans.copyAskedBy,
            gone = false
        )
        val home = homeAfter(record.withHome(listed), check, System.currentTimeMillis())
        val kept = keep(record, record.withHome(home))
        if (old.deletesAt == 0L && home.deletesAt != 0L) tellOfDeletion(kept)
        return kept
    }

    /** The home did not answer a check. */
    suspend fun unreachable() = noted(HomeCheck.Unreachable)

    /** The home answered a check. */
    suspend fun reachable() {
        val record = current()
        keep(record, record.withHome(record.home.copy(unreachableSince = 0)))
    }

    suspend fun dismissNotice() {
        val record = current()
        keep(record, record.withHome(record.home.copy(moveNotice = false)))
    }

    /** The person closed the suggestion to keep a copy. */
    suspend fun dismissCopyHint() {
        val record = current()
        keep(record, record.withHome(record.home.copy(copyHintSeen = true)))
    }

    private suspend fun noted(check: HomeCheck) {
        val record = current()
        val home = homeAfter(record, check, System.currentTimeMillis())
        keep(record, record.withHome(home))
    }

    // The person who deletes knows it already.
    private suspend fun tellOfDeletion(record: CommunityRecord) {
        val deleter = record.home.deletedBy
        if (deleter == record.keys.publicKey.toBase64Url()) return
        val name = deleter?.let { context.members.byKey(it)?.name }
        DeletionNotification(context.app).show(record, name, context.app.settings())
    }

    private suspend fun keep(record: CommunityRecord, changed: CommunityRecord): CommunityRecord =
        if (changed.home == record.home) record else context.remember(changed)

    private fun current(): CommunityRecord =
        checkNotNull(context.state.value) { "this phone is in no community" }
}
