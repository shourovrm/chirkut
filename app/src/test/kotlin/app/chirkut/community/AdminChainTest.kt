package app.chirkut.community

import app.chirkut.encryption.Identity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val COMMUNITY = "AAAAAAAAAAAAAAAAAAAAAA"

class AdminChainTest {
    private val founder = Identity.create()
    private val second = Identity.create()
    private val member = Identity.create()
    private val stranger = Identity.create()

    private fun record(by: Identity, seq: Int, action: AdminAction, subject: Identity) =
        signAdminRecord(by, COMMUNITY, seq, action, subject.publicKey)

    private fun Identity.key() = publicKey.toBase64Url()

    private fun founded() = record(founder, 0, AdminAction.MakeAdmin, founder)

    private fun replay(vararg records: AdminRecord, pinned: Identity? = founder) =
        replayAdminRecords(COMMUNITY, pinned?.key(), records.toList())

    @Test
    fun recordsFromTheFounderSupportTheMembersAndAdminsTheyName() {
        val chain = replay(
            founded(),
            record(founder, 1, AdminAction.Approve, second),
            record(founder, 2, AdminAction.MakeAdmin, second),
            record(second, 3, AdminAction.Approve, member)
        )

        assertEquals(setOf(founder.key(), second.key()), chain.admins)
        assertEquals(setOf(founder.key(), second.key(), member.key()), chain.members)
        assertEquals(4, chain.length)
    }

    @Test
    fun aForgedSignatureIsRejectedAndSoIsEverythingAfterIt() {
        val genuine = record(founder, 1, AdminAction.Approve, member)
        val forged = AdminRecord(1, AdminAction.Approve, member.publicKey, founder.publicKey, stranger.sign(ByteArray(8)))

        val chain = replay(founded(), forged, record(founder, 2, AdminAction.Approve, second))

        assertEquals(1, chain.length)
        assertEquals(setOf(founder.key()), chain.members)
        assertTrue(genuine.isSignedFor(COMMUNITY))
    }

    @Test
    fun anUnsignedRecordIsRejected() {
        val unsigned = AdminRecord(1, AdminAction.MakeAdmin, stranger.publicKey, founder.publicKey, ByteArray(0))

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
        val elsewhere = signAdminRecord(founder, "BBBBBBBBBBBBBBBBBBBBBB", 1, AdminAction.Approve, member.publicKey)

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
    fun withNoRecordsNobodyIsTrusted() {
        val chain = replay()

        assertEquals(Standing.Unconfirmed, chain.standingOf(founder.key(), Standing.Admin))
    }
}
