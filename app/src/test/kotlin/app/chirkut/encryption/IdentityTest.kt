package app.chirkut.encryption

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IdentityTest {
    private val message = "POST\n/c/abc/members".encodeToByteArray()

    @Test
    fun aSignatureVerifiesWithThePublicKey() {
        val identity = Identity.create()

        assertTrue(Identity.verify(identity.publicKey, message, identity.sign(message)))
    }

    @Test
    fun aSignatureDoesNotVerifyForAnotherMessageOrKey() {
        val identity = Identity.create()
        val signature = identity.sign(message)

        assertFalse(Identity.verify(identity.publicKey, "other".encodeToByteArray(), signature))
        assertFalse(Identity.verify(Identity.create().publicKey, message, signature))
    }
}
