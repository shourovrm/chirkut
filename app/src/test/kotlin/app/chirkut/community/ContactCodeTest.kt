package app.chirkut.community


import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

private const val KEY_BYTES = 32
private const val ORIGIN = "https://chirkut.example.workers.dev"
private const val COMMUNITY = "AAAAAAAAAAAAAAAAAAAAAA"

class ContactCodeTest {
    private val key = ByteArray(KEY_BYTES) { it.toByte() }
    private val token = ByteArray(KEY_BYTES) { (it + 100).toByte() }

    @Test
    fun aCodeHasTheFieldsOfTheServerDocument() {
        val code = ContactCode(ORIGIN, COMMUNITY, key, token)

        assertEquals(
            "chirkut://contact?server=https%3A%2F%2Fchirkut.example.workers.dev" +
                "&c=AAAAAAAAAAAAAAAAAAAAAA&key=${key.toBase64Url()}&token=${token.toBase64Url()}",
            code.text()
        )
    }

    @Test
    fun aCodeIsReadBackAsItWasBuilt() {
        val built = ContactCode(ORIGIN, COMMUNITY, key, token)

        val parsed = ContactCode.parse(built.text())

        assertEquals(built.origin, parsed.origin)
        assertEquals(built.community, parsed.community)
        assertArrayEquals(key, parsed.key)
        assertArrayEquals(token, parsed.token)
    }

    @Test
    fun aCodeWithAFieldMissingIsRefused() {
        assertThrows(IllegalArgumentException::class.java) {
            ContactCode.parse("chirkut://contact?server=https%3A%2F%2Fx.dev&c=abc")
        }
        assertThrows(IllegalArgumentException::class.java) { ContactCode.parse("https://x.dev") }
    }
}
