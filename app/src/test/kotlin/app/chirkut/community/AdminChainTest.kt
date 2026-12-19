package app.chirkut.community

import app.chirkut.encryption.Identity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val COMMUNITY = "AAAAAAAAAAAAAAAAAAAAAA"
private const val BACKUP = "https://backup.example/c/BBBBBBBBBBBBBBBBBBBBBB"

class AdminChainTest {
    private val founder = Identity.create()
    private val second = Identity.create()
    private val member = Identity.create()
    private val stranger = Identity.create()

    private fun record(by: Identity, seq: Int, action: AdminAction, subject: Identity, data: String = "") =
        signAdminRecord(by, COMMUNITY, AdminDecision(seq, action, subject.publicKey, data))

    private fun Identity.key() = publicKey.toBase64Url()

    private fun founded() = record(founder, 0, AdminAction.MakeAdmin, founder)

    private fun replay(vararg records: AdminRecord, pinned: Identity? = founder) =
        replayAdminRecords(COMMUNITY, pinned?.key(), records.toList())

    private fun withTwoAdmins() = arrayOf(
        founded(),
        record(founder, 1, AdminAction.Approve, second),
        record(founder, 2, AdminAction.MakeAdmin, second)
    )

    @Test
    fun recordsFromTheFounderSupportTheMembersAndAdminsTheyName() {
        val chain = replay(*withTwoAdmins(), record(second, 3, AdminAction.Approve, member))

        assertEquals(setOf(founder.key(), second.key()), chain.admins)
        assertEquals(setOf(founder.key(), second.key(), member.key()), chain.members)
        assertEquals(4, chain.length)
    }

    @Test
    fun aForgedSignatureIsRejectedAndSoIsEverythingAfterIt() {
        val signedByStranger = record(stranger, 1, AdminAction.Approve, member)
        val forged = AdminRecord(signedByStranger.decision, founder.publicKey, signedByStranger.signature)

        val chain = replay(founded(), forged, record(founder, 2, AdminAction.Approve, second))

        assertEquals(1, chain.length)
        assertEquals(setOf(founder.key()), chain.members)
    }

    @Test
    fun anUnsignedRecordIsRejected() {
        val decision = AdminDecision(1, AdminAction.MakeAdmin, stranger.publicKey)
        val unsigned = AdminRecord(decision, founder.publicKey, ByteArray(0))

        assertEquals(1, replay(founded(), unsigned).length)
    }

    @Test
    fun aRecordFromSomeoneWhoIsNotAnAdminIsRejected() {
        val chain = replay(
            founded(),
            record(founder, 1, AdminAction.Approve, member),
            record(member, 2, AdminAction.MakeAdmin, member)
        )

        assertEquals(setOf(founder.key()), chain.admins)
    }

    @Test
    fun aRecordSignedForAnotherCommunityIsRejected() {
        val decision = AdminDecision(1, AdminAction.Approve, member.publicKey)
        val elsewhere = signAdminRecord(founder, "BBBBBBBBBBBBBBBBBBBBBB", decision)

        assertEquals(1, replay(founded(), elsewhere).length)
    }

    @Test
    fun aGapOrARepeatedNumberIsRejected() {
        assertEquals(1, replay(founded(), record(founder, 2, AdminAction.Approve, member)).length)
        assertEquals(1, replay(founded(), record(founder, 0, AdminAction.Approve, member)).length)
    }

    @Test
    fun theFirstRecordMustBeTheFoundersOwn() {
        val byStranger = record(stranger, 0, AdminAction.MakeAdmin, stranger)

        assertEquals(0, replay(byStranger).length)
        assertEquals(stranger.key(), replay(byStranger, pinned = null).founder)
    }

    @Test
    fun theFirstRecordMustMakeItsSignerAnAdmin() {
        assertEquals(0, replay(record(founder, 0, AdminAction.Approve, member)).length)
        assertEquals(0, replay(record(founder, 0, AdminAction.MakeAdmin, member)).length)
    }

    @Test
    fun aMemberMayRemoveThemselfButNotSomeoneElse() {
        val approved = arrayOf(
            founded(),
            record(founder, 1, AdminAction.Approve, member),
            record(founder, 2, AdminAction.Approve, second)
        )

        val left = replay(*approved, record(member, 3, AdminAction.Remove, member))
        val other = replay(*approved, record(member, 3, AdminAction.Remove, second))

        assertEquals(setOf(founder.key(), second.key()), left.members)
        assertEquals(3, other.members.size)
    }

    @Test
    fun theLastAdminCannotBeRemovedOrStepDown() {
        val steppedDown = replay(founded(), record(founder, 1, AdminAction.RemoveAdmin, founder))
        val removed = replay(founded(), record(founder, 1, AdminAction.Remove, founder))

        assertEquals(1, steppedDown.length)
        assertEquals(1, removed.length)
    }

    @Test
    fun anotherAdminCannotRemoveOrDemoteTheFounder() {
        val demoted = replay(*withTwoAdmins(), record(second, 3, AdminAction.RemoveAdmin, founder))
        val removed = replay(*withTwoAdmins(), record(second, 3, AdminAction.Remove, founder))

        assertEquals(3, demoted.length)
        assertEquals(3, removed.length)
        assertTrue(founder.key() in removed.admins)
    }

    @Test
    fun theFounderCanStepDownThemself() {
        val chain = replay(*withTwoAdmins(), record(founder, 3, AdminAction.RemoveAdmin, founder))

        assertEquals(setOf(second.key()), chain.admins)
    }

    @Test
    fun aServerListNeedsTheRecordsToBeTrusted() {
        val chain = replay(founded(), record(founder, 1, AdminAction.Approve, member))

        assertEquals(Standing.Admin, chain.standingOf(founder.key(), Standing.Admin))
        assertEquals(Standing.Member, chain.standingOf(member.key(), Standing.Member))
        // The server added a person, and promoted a member to admin.
        assertEquals(Standing.Unconfirmed, chain.standingOf(stranger.key(), Standing.Member))
        assertEquals(Standing.Unconfirmed, chain.standingOf(stranger.key(), Standing.Admin))
        assertEquals(Standing.Member, chain.standingOf(member.key(), Standing.Admin))
    }

    @Test
    fun withRecordsThatDoNotHoldNobodyIsTrusted() {
        val chain = replay(record(stranger, 0, AdminAction.MakeAdmin, stranger))

        assertFalse(chain.legacy)
        assertEquals(Standing.Unconfirmed, chain.standingOf(founder.key(), Standing.Admin))
    }

    @Test
    fun aCommunityThatNeverHadRecordsIsTrustedAsItWas() {
        val chain = replay(pinned = null)

        assertTrue(chain.legacy)
        assertEquals(Standing.Admin, chain.standingOf(founder.key(), Standing.Admin))
        assertEquals(Standing.Member, chain.standingOf(member.key(), Standing.Member))
    }

    @Test
    fun aServerCannotTurnACommunityWithRecordsBackIntoOneWithout() {
        val chain = replay(pinned = founder)

        assertFalse(chain.legacy)
        assertEquals(Standing.Unconfirmed, chain.standingOf(founder.key(), Standing.Admin))
    }

    @Test
    fun aBootstrapSignedByAListedAdminSupportsEveryoneItLists() {
        val data = bootstrapData(
            listOf(second.publicKey, founder.publicKey),
            listOf(member.publicKey)
        )
        val bootstrap = record(second, 0, AdminAction.Bootstrap, second, data)

        val chain = replay(bootstrap, pinned = null)

        assertEquals(second.key(), chain.founder)
        assertEquals(setOf(second.key(), founder.key()), chain.admins)
        assertEquals(setOf(second.key(), founder.key(), member.key()), chain.members)
    }

    @Test
    fun aBootstrapFromSomeoneItDoesNotListAsAdminIsRejected() {
        val data = bootstrapData(listOf(founder.publicKey), listOf(stranger.publicKey))

        val chain = replay(record(stranger, 0, AdminAction.Bootstrap, stranger, data), pinned = null)

        assertEquals(0, chain.length)
    }

    @Test
    fun aBootstrapIsAcceptedOnlyOnceAsTheFirstRecord() {
        val data = bootstrapData(listOf(founder.publicKey), emptyList())
        val again = record(founder, 1, AdminAction.Bootstrap, founder, data)

        assertEquals(1, replay(record(founder, 0, AdminAction.Bootstrap, founder, data), again).length)
    }

    @Test
    fun anAdminNamesTheBackupHomeAndAMemberCannot() {
        val named = replay(*withTwoAdmins(), record(second, 3, AdminAction.AddBackup, second, BACKUP))
        val byMember = replay(
            *withTwoAdmins(),
            record(founder, 3, AdminAction.Approve, member),
            record(member, 4, AdminAction.AddBackup, member, BACKUP)
        )

        assertEquals(BACKUP, named.backup)
        assertEquals(null, byMember.backup)
    }
}
