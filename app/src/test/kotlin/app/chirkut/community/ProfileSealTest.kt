package app.chirkut.community


import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

private const val SECRET_BYTES = 32
private const val NONCE_BYTES = 12

class ProfileSealTest {
    private val secret = ByteArray(SECRET_BYTES) { it.toByte() }
    private val plain = "{\"name\":\"Rina\"}".encodeToByteArray()

    @Test
    fun aSealedProfileOpensUnderTheSameSecret() {
        val sealed = sealBytes(plain, secret)

        assertArrayEquals(plain, openBytes(sealed, secret))
    }

    @Test
    fun everySealingUsesANewNonce() {
        val first = sealBytes(plain, secret)
        val second = sealBytes(plain, secret)

        val firstNonce = first.copyOfRange(0, NONCE_BYTES)
        assertFalse(firstNonce.contentEquals(second.copyOfRange(0, NONCE_BYTES)))
    }

    @Test
    fun anotherSecretCannotOpenIt() {
        val sealed = sealBytes(plain, secret)
        val other = ByteArray(SECRET_BYTES) { (it + 1).toByte() }

        assertThrows(IllegalArgumentException::class.java) { openBytes(sealed, other) }
    }

    @Test
    fun aChangedByteIsNoticed() {
        val sealed = sealBytes(plain, secret)
        sealed[sealed.size - 1] = (sealed[sealed.size - 1] + 1).toByte()

        assertThrows(IllegalArgumentException::class.java) { openBytes(sealed, secret) }
    }

    @Test
    fun bytesTooShortToHoldANonceAreRefused() {
        assertThrows(IllegalArgumentException::class.java) {
            openBytes(ByteArray(NONCE_BYTES), secret)
        }
    }
}
