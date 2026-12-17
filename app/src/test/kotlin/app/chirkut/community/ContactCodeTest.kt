package app.chirkut.community

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

private const val KEY_BYTES = 32

class ContactCodeTest {
    private val home = CommunityAddress("https://chirkut.example.dev", "AAAAAAAAAAAAAAAAAAAAAA")
    private val key = ByteArray(KEY_BYTES) { it.toByte() }
    private val token = ByteArray(KEY_BYTES) { (it + 100).toByte() }

    @Test
    fun aCodeIsALinkWhoseSecretsFollowTheHash() {
        val code = ContactCode("Rahima & Co", home, key, token)

        assertEquals(
            "https://chirkut.example.dev/c/AAAAAAAAAAAAAAAAAAAAAA" +
                "#contact=Rahima+%26+Co&key=${key.toBase64Url()}&token=${token.toBase64Url()}",
            code.text()
        )
    }

    @Test
    fun aCodeIsReadBackAsItWasBuilt() {
        val parsed = ContactCode.parse(" ${ContactCode("রহিমা", home, key, token).text()}\n")

        assertEquals("রহিমা", parsed.name)
        assertEquals(home, parsed.home)
        assertArrayEquals(key, parsed.key)
        assertArrayEquals(token, parsed.token)
    }

    @Test
    fun textThatIsNoContactCodeIsRefused() {
        val good = ContactCode("Rahima", home, key, token).text()
        val others = listOf(
            "https://x.dev",
            good.replace("https://", "http://"),
            good.substringBefore("&token"),
            good.replace("#contact=Rahima", "#invite=abc")
        )
        for (text in others) {
            assertFalse(ContactCode.isContactCode(text))
            assertThrows(IllegalArgumentException::class.java) { ContactCode.parse(text) }
        }
    }
}
