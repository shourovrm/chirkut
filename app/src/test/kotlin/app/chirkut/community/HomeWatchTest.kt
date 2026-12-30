package app.chirkut.community

import app.chirkut.encryption.Identity
import app.chirkut.storage.CommunityKeys
import app.chirkut.storage.CommunityRecord
import app.chirkut.storage.HomeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val COMMUNITY = "AAAAAAAAAAAAAAAAAAAAAA"
private const val DAY = 24L * 60 * 60 * 1000

class HomeWatchTest {
    private val founder = Identity.create()
    private val member = Identity.create()

    private fun signed(seq: Int, action: AdminAction, subject: Identity) =
        signAdminRecord(founder, COMMUNITY, AdminDecision(seq, action, subject.publicKey))

    private fun records() = listOf(
        signed(0, AdminAction.MakeAdmin, founder),
        signed(1, AdminAction.Approve, member)
    )

    private fun chainOf(list: List<AdminRecord>) =
        replayAdminRecords(COMMUNITY, founder.publicKey.toBase64Url(), list)

    @Test
    fun recordsThatAllHoldAreFine() {
        val list = records()

        assertEquals(HomeCheck.Fine, checkList(chainOf(list), list.size, 2))
    }

    @Test
    fun aRecordThatDoesNotVerifyMakesTheHomeUntrustworthy() {
        val forged = AdminRecord(records()[1].decision, member.publicKey, records()[1].signature)
        val list = listOf(records()[0], forged)

        assertEquals(HomeCheck.Untrustworthy, checkList(chainOf(list), list.size, 0))
    }

    @Test
    fun fewerRecordsThanThisPhoneSawBeforeMeansTheNewestWereDropped() {
        val list = records().take(1)

        assertEquals(HomeCheck.Untrustworthy, checkList(chainOf(list), list.size, 2))
    }

    @Test
    fun aCommunityWithoutRecordsHasNothingToFail() {
        val chain = replayAdminRecords(COMMUNITY, null, emptyList())

        assertEquals(HomeCheck.Fine, checkList(chain, 0, 0))
    }

    @Test
    fun anUntrustworthyHomeIsLeftAtOnce() {
        assertTrue(watchHome(0, 5 * DAY, HomeCheck.Untrustworthy).switchNow)
    }

    @Test
    fun anUnreachableHomeIsLeftAfterThreeDays() {
        val first = watchHome(0, 10 * DAY, HomeCheck.Unreachable)
        val later = watchHome(first.unreachableSince, 12 * DAY, HomeCheck.Unreachable)
        val third = watchHome(first.unreachableSince, 13 * DAY, HomeCheck.Unreachable)

        assertEquals(10 * DAY, first.unreachableSince)
        assertFalse(first.switchNow)
        assertFalse(later.switchNow)
        assertTrue(third.switchNow)
    }

    @Test
    fun aHomeThatAnswersClearsTheWait() {
        val answered = watchHome(10 * DAY, 11 * DAY, HomeCheck.Fine)

        assertEquals(0, answered.unreachableSince)
        assertFalse(answered.switchNow)
    }

    @Test
    fun theBackupIsOfferedOnlyToAnAdminOfTwoWithRecords() {
        val started = HomeState(recordCount = 1)

        assertTrue(community(Standing.Admin, started).canAddBackup(admins = 2))
        assertFalse(community(Standing.Member, started).canAddBackup(admins = 2))
        assertFalse(community(Standing.Unconfirmed, started).canAddBackup(admins = 2))
        assertFalse(community(Standing.Admin, started).canAddBackup(admins = 1))
        assertFalse(community(Standing.Admin, HomeState()).canAddBackup(admins = 2))
    }

    @Test
    fun whileACommunityIsEndingOneAdminMayKeepACopy() {
        val ending = HomeState(recordCount = 1, deletesAt = DAY)
        val withoutRecords = HomeState(deletesAt = DAY)

        assertTrue(community(Standing.Admin, ending).canAddBackup(admins = 1))
        assertFalse(community(Standing.Member, ending).canAddBackup(admins = 1))
        assertFalse(community(Standing.Admin, withoutRecords).canAddBackup(admins = 1))
    }

    private fun community(standing: Standing, home: HomeState): CommunityRecord {
        val none = ByteArray(0)
        val keys = CommunityKeys(none, none, none, none)
        return CommunityRecord("id", "https://home.test", "Family", keys, standing.name)
            .withHome(home)
    }
}
