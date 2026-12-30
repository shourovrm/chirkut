package app.chirkut.community

import app.chirkut.storage.CommunityRecord
import app.chirkut.storage.HomeState

private const val UNREACHABLE_MILLIS = 3L * 24 * 60 * 60 * 1000

// A home that lost the community may be mid-change at Cloudflare, so it gets an hour.
private const val MISSING_MILLIS = 60L * 60 * 1000

/**
 * What a look at the home in use showed. [Deleted] is its own word that the community was
 * deleted; [Missing] is a home that does not know the community.
 */
enum class HomeCheck { Fine, Unreachable, Untrustworthy, Deleted, Missing }

/** [unreachableSince] is 0 while the home answers; [switchNow] says to move to the backup. */
class HomeWatch(val unreachableSince: Long, val switchNow: Boolean)

/**
 * A home that sends records which do not verify, or fewer than this phone saw before (so
 * its newest records were dropped), cannot be trusted. A community with no records yet cannot
 * fail this: there is nothing to check.
 */
fun checkList(chain: AdminChain, listedRecords: Int, seenBefore: Int): HomeCheck = when {
    chain.legacy -> HomeCheck.Fine
    chain.length < listedRecords || listedRecords < seenBefore -> HomeCheck.Untrustworthy
    else -> HomeCheck.Fine
}

/**
 * Whether to leave the home: at once when it cannot be trusted or deleted the community, after
 * an hour of not knowing it, and when it has not answered for three days of checks.
 */
fun watchHome(unreachableSince: Long, now: Long, check: HomeCheck): HomeWatch = when (check) {
    HomeCheck.Fine -> HomeWatch(0, false)
    HomeCheck.Untrustworthy, HomeCheck.Deleted -> HomeWatch(unreachableSince, true)
    HomeCheck.Unreachable -> waited(unreachableSince, now, UNREACHABLE_MILLIS)
    HomeCheck.Missing -> waited(unreachableSince, now, MISSING_MILLIS)
}

private fun waited(unreachableSince: Long, now: Long, millis: Long): HomeWatch {
    val since = if (unreachableSince == 0L) now else unreachableSince
    return HomeWatch(since, now - since >= millis)
}

/**
 * What the phone keeps after a [check] of the home of [record]. When it is time to leave that
 * home the phone moves to the backup; a deleted community without one is gone.
 */
fun homeAfter(record: CommunityRecord, check: HomeCheck, now: Long): HomeState {
    val watch = watchHome(record.home.unreachableSince, now, check)
    val home = record.home.copy(unreachableSince = watch.unreachableSince)
    if (!watch.switchNow) return home
    val backup = record.backup()
    val isDeleted = check == HomeCheck.Deleted || check == HomeCheck.Missing
    return if (backup == null) home.copy(gone = isDeleted) else movedTo(home, backup)
}

// What was known of the old home does not hold for the new one.
private fun movedTo(home: HomeState, backup: CommunityAddress) = home.copy(
    movedTo = backup.text(),
    moveNotice = true,
    recordCount = 0,
    unreachableSince = 0,
    deletesAt = 0,
    deletedBy = null,
    copyAskedBy = null
)

/**
 * Whether the home in use can say that a member was removed: the first server always can, a
 * home the phone moved to only once it has sent a member list, as it may not hold them yet.
 */
fun knowsItsMembers(home: HomeState): Boolean = home.movedTo == null || home.recordCount > 0

/**
 * Only an admin sees the offer, and only once the signed records are started. It takes two
 * [admins], unless the community is about to end.
 */
fun CommunityRecord.canAddBackup(admins: Int): Boolean {
    val enoughAdmins = admins >= 2 || home.deletesAt > 0
    return standingOf() == Standing.Admin && enoughAdmins && home.recordCount > 0
}
