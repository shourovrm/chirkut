package app.chirkut.community

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

private const val COMMUNITY = "AAAAAAAAAAAAAAAAAAAAAA"
private const val SECRET_BYTES = 32

class InviteLinkTest {
    private val secret = ByteArray(SECRET_BYTES) { it.toByte() }

    @Test
    fun aLinkHasTheFormOfTheMessagingDocument() {
        val link = InviteLink("https://chirkut.example.workers.dev", COMMUNITY, "code123", secret)

        assertEquals(
            "https://chirkut.example.workers.dev/c/$COMMUNITY#invite=code123" +
                "&key=${secret.toBase64Url()}",
            link.text()
        )
    }

    @Test
    fun aLinkIsReadBackAsItWasBuilt() {
        val built = InviteLink("https://chirkut.example.workers.dev", COMMUNITY, "code123", secret)

        val parsed = InviteLink.parse(" ${built.text()}\n")

        assertEquals(built.origin, parsed.origin)
        assertEquals(COMMUNITY, parsed.community)
        assertEquals("code123", parsed.code)
        assertArrayEquals(secret, parsed.secret)
    }

    @Test
    fun aLinkIsFoundInsideAWholeMessage() {
        val link =
            InviteLink("https://chirkut.example.workers.dev", COMMUNITY, "code123", secret).text()
        val message = "1. Get the app:\nhttps://github.com/a/b.apk\n\n2. Open this link:\n$link\n"

        assertEquals(link, InviteLink.findIn(message))
        assertNull(InviteLink.findIn("https://github.com/a/b.apk"))
    }

    @Test
    fun textThatIsNoInviteLinkIsRefused() {
        val key = secret.toBase64Url()

        assertThrows(IllegalArgumentException::class.java) { InviteLink.parse("hello") }
        assertThrows(IllegalArgumentException::class.java) {
            InviteLink.parse("http://x.dev/c/$COMMUNITY#invite=a&key=$key")
        }
        assertThrows(IllegalArgumentException::class.java) {
            InviteLink.parse("https://x.dev/c/short#invite=a&key=$key")
        }
        assertThrows(IllegalArgumentException::class.java) {
            InviteLink.parse("https://x.dev/c/$COMMUNITY#invite=a&key=tooshort")
        }
    }
}
