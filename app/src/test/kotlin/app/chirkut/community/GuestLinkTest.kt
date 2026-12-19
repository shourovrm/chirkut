package app.chirkut.community

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private const val KEY_BYTES = 32
private const val ORIGIN = "https://chirkut.example.workers.dev"
private const val COMMUNITY = "AAAAAAAAAAAAAAAAAAAAAA"
private const val PASS = "BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB"

class GuestLinkTest {
    private val key = ByteArray(KEY_BYTES) { it.toByte() }
    private val token = ByteArray(KEY_BYTES) { (it + 100).toByte() }
    private val member = ContactCode("Rina Akter", CommunityAddress(ORIGIN, COMMUNITY), key, token)

    @Test
    fun aLinkHasThePassAndTheMembersContactAfterTheHash() {
        val text = GuestLink(PASS, member).text()

        assertEquals(
            "$ORIGIN/c/$COMMUNITY#guest=$PASS&name=Rina+Akter" +
                "&key=${key.toBase64Url()}&token=${token.toBase64Url()}",
            text
        )
    }

    @Test
    fun aLinkIsReadBackAsItWasBuilt() {
        val parsed = GuestLink.parse(GuestLink(PASS, member).text())

        assertEquals(PASS, parsed.pass)
        assertEquals("Rina Akter", parsed.member.name)
        assertEquals(CommunityAddress(ORIGIN, COMMUNITY), parsed.member.home)
        assertArrayEquals(key, parsed.member.key)
        assertArrayEquals(token, parsed.member.token)
    }

    @Test
    fun aNameWithMarksSurvivesTheRoundTrip() {
        val named = ContactCode("রিনা & Co", member.home, key, token)

        assertEquals("রিনা & Co", GuestLink.parse(GuestLink(PASS, named).text()).member.name)
    }

    @Test
    fun onlyAGuestLinkIsTakenForOne() {
        assertTrue(GuestLink.isGuestLink(GuestLink(PASS, member).text()))
        assertFalse(GuestLink.isGuestLink(member.text()))
        assertFalse(GuestLink.isGuestLink("hello"))
    }

    @Test
    fun aLinkWithAPartMissingIsRefused() {
        val withoutToken = GuestLink(PASS, member).text().substringBeforeLast("&token=")

        assertThrows(IllegalArgumentException::class.java) { GuestLink.parse(withoutToken) }
    }
}
