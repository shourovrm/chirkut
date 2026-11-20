package app.chirkut.community


import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SetupLinkTest {
    @Test
    fun theLinkOfTheSetupPageIsRead() {
        val link = SetupLink.parse(
            "chirkut://setup?server=https://chirkut.example.workers.dev&code=abc-DEF_123"
        )

        assertEquals("https://chirkut.example.workers.dev", link.origin)
        assertEquals("abc-DEF_123", link.code)
    }

    @Test
    fun aLinkIsReadBackAsItWasBuilt() {
        val built = SetupLink("https://chirkut.example.workers.dev", "abc-DEF_123")

        val parsed = SetupLink.parse(built.text())

        assertEquals(built.origin, parsed.origin)
        assertEquals(built.code, parsed.code)
    }

    @Test
    fun anotherLinkIsRefused() {
        assertThrows(IllegalArgumentException::class.java) {
            SetupLink.parse("chirkut://contact?x=1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            SetupLink.parse("chirkut://setup?server=a")
        }
    }
}
