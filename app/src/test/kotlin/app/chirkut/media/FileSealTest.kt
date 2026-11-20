package app.chirkut.media

import java.security.GeneralSecurityException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class FileSealTest {
    private val plain = "a sealed photo".encodeToByteArray()

    @Test
    fun aSealedFileOpensWithItsKey() {
        val key = FileSeal.newKey()
        assertArrayEquals(plain, FileSeal.open(FileSeal.seal(plain, key), key))
    }

    @Test
    fun aKeyIsThirtyTwoBytesAndNeverRepeats() {
        assertEquals(32, FileSeal.newKey().size)
        assertFalse(FileSeal.newKey().contentEquals(FileSeal.newKey()))
    }

    @Test(expected = GeneralSecurityException::class)
    fun aWrongKeyDoesNotOpenIt() {
        FileSeal.open(FileSeal.seal(plain, FileSeal.newKey()), FileSeal.newKey())
    }

    @Test(expected = GeneralSecurityException::class)
    fun aChangedFileDoesNotOpen() {
        val key = FileSeal.newKey()
        val sealed = FileSeal.seal(plain, key)
        sealed[sealed.size - 1] = (sealed.last() + 1).toByte()
        FileSeal.open(sealed, key)
    }
}
