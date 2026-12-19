package app.chirkut.community

import app.chirkut.messaging.SealedFile
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

private const val SECRET_BYTES = 32
private const val NONCE_BYTES = 12

class ProfileSealTest {
    private val secret = ByteArray(SECRET_BYTES) { it.toByte() }
    private val plain = "{\"name\":\"Rina\"}".encodeToByteArray()
    private val rina = ByteArray(SECRET_BYTES) { 7 }
    private val mallory = ByteArray(SECRET_BYTES) { 8 }
    private val profile = Profile("Rina", "", ByteArray(4) { it.toByte() })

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
    fun aProfilePhotoSurvivesSealing() {
        val photo = SealedFile("file-1", "key-1", "photo.jpg", size = 2048, mime = "image/jpeg")
        val withPhoto = Profile("Rina", "", ByteArray(4) { it.toByte() }, photo)

        assertEquals(photo, openProfile(sealProfile(withPhoto, rina, secret), rina, secret).photo)
    }

    @Test
    fun aProfileWithoutPhotoOpensWithNoPhoto() {
        assertNull(openProfile(sealProfile(profile, rina, secret), rina, secret).photo)
    }

    @Test
    fun aProfileListedUnderAnotherMembersKeyIsRefused() {
        val sealed = sealProfile(profile, rina, secret)

        assertThrows(IllegalArgumentException::class.java) {
            openProfile(sealed, mallory, secret)
        }
    }

    @Test
    fun aProfileThatNamesNoKeyIsRefused() {
        val older = "{\"name\":\"Rina\",\"about\":\"\",\"deliveryToken\":\"AAEC\"}"
        val sealed = sealBytes(older.encodeToByteArray(), secret)

        assertThrows(IllegalArgumentException::class.java) { openProfile(sealed, rina, secret) }
    }

    @Test
    fun bytesTooShortToHoldANonceAreRefused() {
        assertThrows(IllegalArgumentException::class.java) {
            openBytes(ByteArray(NONCE_BYTES), secret)
        }
    }
}
