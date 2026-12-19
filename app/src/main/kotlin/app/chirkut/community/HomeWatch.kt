package app.chirkut.community

private const val UNREACHABLE_MILLIS = 3L * 24 * 60 * 60 * 1000

/** What a look at the community's main home showed. */
enum class HomeCheck { Fine, Unreachable, Untrustworthy }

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
 * Whether to move to the backup: at once when the home cannot be trusted, and when it has
 * not answered for three days of checks.
 */
fun watchHome(unreachableSince: Long, now: Long, check: HomeCheck): HomeWatch = when (check) {
    HomeCheck.Fine -> HomeWatch(0, false)
    HomeCheck.Untrustworthy -> HomeWatch(unreachableSince, true)
    HomeCheck.Unreachable -> {
        val since = if (unreachableSince == 0L) now else unreachableSince
        HomeWatch(since, now - since >= UNREACHABLE_MILLIS)
    }
}

/** Only an admin sees the offer, and only once two admins stand in the signed records. */
fun canAddBackup(standing: Standing, admins: Int, recordsStarted: Boolean): Boolean =
    standing == Standing.Admin && admins >= 2 && recordsStarted
