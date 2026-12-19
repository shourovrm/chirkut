package app.chirkut.encryption

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GroupEncryptionTest {
    private val hello = "The lift is working".encodeToByteArray()
    private val aliceIdentity = Identity.create()
    private val bobIdentity = Identity.create()
    private val carolIdentity = Identity.create()

    private fun aliceAndBob(): Pair<GroupEncryption, GroupEncryption> {
        val alice = GroupEncryption.create(aliceIdentity)
        val bobKeyPackage = GroupEncryption.newKeyPackage(bobIdentity)
        val added = alice.add(listOf(bobIdentity.publicKey), listOf(bobKeyPackage.publicBytes))
        val bob = GroupEncryption.join(added.welcome, bobKeyPackage)
        return alice to bob
    }

    @Test
    fun aMemberAddedByKeyPackageReadsWhatTheOtherSends() {
        val (alice, bob) = aliceAndBob()

        val received = bob.receive(alice.encrypt(hello)) as Received.Message

        assertArrayEquals(hello, received.content)
        assertArrayEquals(aliceIdentity.publicKey, received.sender)
        assertEquals(2, bob.members().size)
    }

    @Test
    fun onlyALastResortPackageIsMarkedAsOne() {
        val lastResort = GroupEncryption.newLastResortKeyPackage(bobIdentity)
        val oneUse = GroupEncryption.newKeyPackage(bobIdentity)
        assertTrue(GroupEncryption.isLastResort(lastResort.publicBytes))
        assertFalse(GroupEncryption.isLastResort(oneUse.publicBytes))
    }

    @Test
    fun aLastResortPackageStillAddsMembersToTwoGroups() {
        val lastResort = GroupEncryption.newLastResortKeyPackage(bobIdentity)
        for (inviter in listOf(aliceIdentity, carolIdentity)) {
            val added = GroupEncryption.create(inviter)
                .add(listOf(bobIdentity.publicKey), listOf(lastResort.publicBytes))
            assertEquals(2, GroupEncryption.join(added.welcome, lastResort).members().size)
        }
    }

    @Test
    fun bothDirectionsWork() {
        val (alice, bob) = aliceAndBob()

        val received = alice.receive(bob.encrypt(hello))

        assertArrayEquals(hello, (received as Received.Message).content)
    }

    @Test
    fun theEncryptedBytesDoNotContainTheText() {
        val (alice, _) = aliceAndBob()

        val sealed = String(alice.encrypt(hello), Charsets.ISO_8859_1)

        assertFalse(sealed.contains("lift"))
    }

    @Test
    fun aSavedGroupKeepsWorkingAfterItIsRestored() {
        val (alice, bob) = aliceAndBob()

        val restoredBob = GroupEncryption.restore(bob.save())
        val received = restoredBob.receive(alice.encrypt(hello))

        assertArrayEquals(hello, (received as Received.Message).content)
    }

    @Test
    fun aThirdMemberJoinsAndTheOthersLearnOfTheChange() {
        val (alice, bob) = aliceAndBob()
        val carolKeyPackage = GroupEncryption.newKeyPackage(carolIdentity)

        val added = alice.add(listOf(carolIdentity.publicKey), listOf(carolKeyPackage.publicBytes))
        val change = bob.receive(added.commit)
        val carol = GroupEncryption.join(added.welcome, carolKeyPackage)

        assertTrue(change is Received.MembershipChanged)
        assertArrayEquals(hello, (carol.receive(bob.encrypt(hello)) as Received.Message).content)
    }

    @Test
    fun aKeyPackageSignedWithTheMembersIdentityKeyIsAccepted() {
        val alice = GroupEncryption.create(aliceIdentity)
        val bobKeyPackage = GroupEncryption.newKeyPackage(bobIdentity)

        val added = alice.add(listOf(bobIdentity.publicKey), listOf(bobKeyPackage.publicBytes))

        assertEquals(2, GroupEncryption.join(added.welcome, bobKeyPackage).members().size)
    }

    @Test
    fun aKeyPackageSignedWithAnotherKeyIsRefused() {
        val alice = GroupEncryption.create(aliceIdentity)
        val impostorKeyPackage = GroupEncryption.newKeyPackage(carolIdentity)

        assertThrows(IllegalArgumentException::class.java) {
            alice.add(listOf(bobIdentity.publicKey), listOf(impostorKeyPackage.publicBytes))
        }
    }
}
