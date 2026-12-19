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

    private fun Identity.signs(seq: Int, action: AdminAction, subject: Identity) =
        signAdminRecord(this, COMMUNITY, AdminDecision(seq, action, subject.publicKey))

    private fun signsWithData(by: Identity, decision: AdminDecision) =
        signAdminRecord(by, COMMUNITY, decision)

    private fun Identity.key() = publicKey.toBase64Url()

    private fun founded() = founder.signs(0, AdminAction.MakeAdmin, founder)

    private fun replay(vararg records: AdminRecord, pinned: Identity? = founder) =
        replayAdminRecords(COMMUNITY, pinned?.key(), records.toList())

    private fun withTwoAdmins() = arrayOf(
        founded(),
        founder.signs(1, AdminAction.Approve, second),
        founder.signs(2, AdminAction.MakeAdmin, second)
    )

    @Test
    fun recordsFromTheFounderSupportTheMembersAndAdminsTheyName() {
        val chain = replay(*withTwoAdmins(), second.signs(3, AdminAction.Approve, member))

        assertEquals(setOf(founder.key(), second.key()), chain.admins)
        assertEquals(setOf(founder.key(), second.key(), member.key()), chain.members)
        assertEquals(4, chain.length)
    }

    @Test
    fun aForgedSignatureIsRejectedAndSoIsEverythingAfterIt() {
        val signedByStranger = stranger.signs(1, AdminAction.Approve, member)
        val forged =
            AdminRecord(signedByStranger.decision, founder.publicKey, signedByStranger.signature)

        val chain = replay(founded(), forged, founder.signs(2, AdminAction.Approve, second))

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
            founder.signs(1, AdminAction.Approve, member),
            member.signs(2, AdminAction.MakeAdmin, member)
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
        assertEquals(1, replay(founded(), founder.signs(2, AdminAction.Approve, member)).length)
        assertEquals(1, replay(founded(), founder.signs(0, AdminAction.Approve, member)).length)
    }

    @Test
    fun theFirstRecordMustBeTheFoundersOwn() {
        val byStranger = stranger.signs(0, AdminAction.MakeAdmin, stranger)

        assertEquals(0, replay(byStranger).length)
        assertEquals(stranger.key(), replay(byStranger, pinned = null).founder)
    }

    @Test
    fun theFirstRecordMustMakeItsSignerAnAdmin() {
        assertEquals(0, replay(founder.signs(0, AdminAction.Approve, member)).length)
        assertEquals(0, replay(founder.signs(0, AdminAction.MakeAdmin, member)).length)
    }

    @Test
    fun aMemberMayRemoveThemselfButNotSomeoneElse() {
        val approved = arrayOf(
            founded(),
            founder.signs(1, AdminAction.Approve, member),
            founder.signs(2, AdminAction.Approve, second)
        )

        val left = replay(*approved, member.signs(3, AdminAction.Remove, member))
        val other = replay(*approved, member.signs(3, AdminAction.Remove, second))

        assertEquals(setOf(founder.key(), second.key()), left.members)
        assertEquals(3, other.members.size)
    }

    @Test
    fun theLastAdminCannotBeRemovedOrStepDown() {
        val steppedDown = replay(founded(), founder.signs(1, AdminAction.RemoveAdmin, founder))
        val removed = replay(founded(), founder.signs(1, AdminAction.Remove, founder))

        assertEquals(1, steppedDown.length)
        assertEquals(1, removed.length)
    }

    @Test
    fun anotherAdminCannotRemoveOrDemoteTheFounder() {
        val demoted = replay(*withTwoAdmins(), second.signs(3, AdminAction.RemoveAdmin, founder))
        val removed = replay(*withTwoAdmins(), second.signs(3, AdminAction.Remove, founder))

        assertEquals(3, demoted.length)
        assertEquals(3, removed.length)
        assertTrue(founder.key() in removed.admins)
    }

    @Test
    fun theFounderCanStepDownThemself() {
        val chain = replay(*withTwoAdmins(), founder.signs(3, AdminAction.RemoveAdmin, founder))

        assertEquals(setOf(second.key()), chain.admins)
    }

    @Test
    fun aServerListNeedsTheRecordsToBeTrusted() {
        val chain = replay(founded(), founder.signs(1, AdminAction.Approve, member))

        assertEquals(Standing.Admin, chain.standingOf(founder.key(), Standing.Admin))
        assertEquals(Standing.Member, chain.standingOf(member.key(), Standing.Member))
        // The server added a person, and promoted a member to admin.
        assertEquals(Standing.Unconfirmed, chain.standingOf(stranger.key(), Standing.Member))
        assertEquals(Standing.Unconfirmed, chain.standingOf(stranger.key(), Standing.Admin))
        assertEquals(Standing.Member, chain.standingOf(member.key(), Standing.Admin))
    }

    @Test
    fun withRecordsThatDoNotHoldNobodyIsTrusted() {
        val chain = replay(stranger.signs(0, AdminAction.MakeAdmin, stranger))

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
        val bootstrap =
            signsWithData(second, AdminDecision(0, AdminAction.Bootstrap, second.publicKey, data))

        val chain = replay(bootstrap, pinned = null)

        assertEquals(second.key(), chain.founder)
        assertEquals(setOf(second.key(), founder.key()), chain.admins)
        assertEquals(setOf(second.key(), founder.key(), member.key()), chain.members)
    }

    @Test
    fun aBootstrapFromSomeoneItDoesNotListAsAdminIsRejected() {
        val data = bootstrapData(listOf(founder.publicKey), listOf(stranger.publicKey))

        val chain =
            replay(
                signsWithData(
                    stranger,
                    AdminDecision(0, AdminAction.Bootstrap, stranger.publicKey, data)
                ),
                pinned = null
            )

        assertEquals(0, chain.length)
    }

    @Test
    fun aBootstrapIsAcceptedOnlyOnceAsTheFirstRecord() {
        val data = bootstrapData(listOf(founder.publicKey), emptyList())
        val again =
            signsWithData(founder, AdminDecision(1, AdminAction.Bootstrap, founder.publicKey, data))

        assertEquals(
            1,
            replay(
                signsWithData(
                    founder,
                    AdminDecision(0, AdminAction.Bootstrap, founder.publicKey, data)
                ),
                again
            ).length
        )
    }

    @Test
    fun anAdminNamesTheBackupHomeAndAMemberCannot() {
        val named =
            replay(
                *withTwoAdmins(),
                signsWithData(
                    second,
                    AdminDecision(3, AdminAction.AddBackup, second.publicKey, BACKUP)
                )
            )
        val byMember = replay(
            *withTwoAdmins(),
            founder.signs(3, AdminAction.Approve, member),
            signsWithData(member, AdminDecision(4, AdminAction.AddBackup, member.publicKey, BACKUP))
        )

        assertEquals(BACKUP, named.backup)
        assertEquals(null, byMember.backup)
    }
}
