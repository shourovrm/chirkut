package app.chirkut.community

import app.chirkut.storage.CommunityKeys
import app.chirkut.storage.CommunityRecord
import app.chirkut.storage.HomeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val SERVER = "https://home.test"
private const val ID = "AAAAAAAAAAAAAAAAAAAAAA"
private const val COPY = "https://copy.test/c/BBBBBBBBBBBBBBBBBBBBBB"
private const val NEWER_COPY = "https://newer.test/c/CCCCCCCCCCCCCCCCCCCCCC"
private const val HOUR = 60L * 60 * 1000
private const val NOW = 100 * HOUR

class HomeAfterTest {
    private fun community(home: HomeState): CommunityRecord {
        val none = ByteArray(0)
        val keys = CommunityKeys(none, none, none, none)
        return CommunityRecord(ID, SERVER, "Family", keys, Standing.Member.name).withHome(home)
    }

    private val withCopy = HomeState(
        recordCount = 3,
        backupAddress = COPY,
        deletesAt = NOW,
        deletedBy = "someone",
        copyAskedBy = "another"
    )

    @Test
    fun theHomeInUseIsTheFirstServerUntilThePhoneMoves() {
        val record = community(HomeState(backupAddress = COPY))

        assertEquals("$SERVER/c/$ID", record.address().text())
        assertEquals(COPY, record.backup()?.text())
    }

    @Test
    fun theBackupInUseIsNoBackupAndANewerOneIs() {
        val moved = community(HomeState(backupAddress = COPY, movedTo = COPY))
        val again = community(HomeState(backupAddress = NEWER_COPY, movedTo = COPY))

        assertEquals(COPY, moved.address().text())
        assertNull(moved.backup())
        assertEquals(NEWER_COPY, again.backup()?.text())
    }

    @Test
    fun aMovedCommunityIsKnownByBothOfItsIds() {
        val moved = community(HomeState(backupAddress = COPY, movedTo = COPY))

        assertTrue(moved.isKnownAs(ID))
        assertTrue(moved.isKnownAs("BBBBBBBBBBBBBBBBBBBBBB"))
        assertFalse(moved.isKnownAs("CCCCCCCCCCCCCCCCCCCCCC"))
    }

    @Test
    fun aDeletedCommunityMovesToItsBackupAtOnce() {
        val home = homeAfter(community(withCopy), HomeCheck.Deleted, NOW)

        assertEquals(COPY, home.movedTo)
        assertTrue(home.moveNotice)
        assertFalse(home.gone)
        assertEquals(0, home.recordCount)
        assertEquals(0L, home.deletesAt)
        assertNull(home.deletedBy)
        assertNull(home.copyAskedBy)
    }

    @Test
    fun aPhoneThatMovedOnceCanMoveToANewerBackup() {
        val record = community(HomeState(backupAddress = NEWER_COPY, movedTo = COPY))

        assertEquals(NEWER_COPY, homeAfter(record, HomeCheck.Deleted, NOW).movedTo)
    }

    @Test
    fun aDeletedCommunityWithoutABackupIsGone() {
        assertTrue(homeAfter(community(HomeState()), HomeCheck.Deleted, NOW).gone)
    }

    @Test
    fun aHomeThatDoesNotKnowTheCommunityGetsAnHour() {
        val first = homeAfter(community(HomeState()), HomeCheck.Missing, NOW)
        val soon = homeAfter(community(first), HomeCheck.Missing, NOW + HOUR - 1)
        val late = homeAfter(community(first), HomeCheck.Missing, NOW + HOUR)

        assertFalse(first.gone)
        assertFalse(soon.gone)
        assertTrue(late.gone)
    }

    @Test
    fun aHomeThatDoesNotAnswerNeverMakesTheCommunityGone() {
        val record = community(HomeState(unreachableSince = 1))

        val home = homeAfter(record, HomeCheck.Unreachable, 1000 * HOUR)

        assertFalse(home.gone)
        assertNull(home.movedTo)
    }

    @Test
    fun onlyAHomeThatHasSentAListCanSayAMemberWasRemoved() {
        assertTrue(knowsItsMembers(HomeState()))
        assertFalse(knowsItsMembers(HomeState(movedTo = COPY)))
        assertTrue(knowsItsMembers(HomeState(movedTo = COPY, recordCount = 2)))
    }
}
