package app.chirkut.community

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KeptInviteTest {
    @Test
    fun aKeptInviteIsReadBackAsItWasWritten() {
        val written = KeptInvite("Zq8-nT_4", InvitePeople.Group, 1_798_000_000_000)
        val read = checkNotNull(KeptInvite.parse(written.text()))
        assertEquals("Zq8-nT_4", read.code)
        assertEquals(InvitePeople.Group, read.people)
        assertEquals(1_798_000_000_000, read.endsAt)
    }

    @Test
    fun anythingElseIsNoInvite() {
        assertNull(KeptInvite.parse(""))
        assertNull(KeptInvite.parse("code:Group"))
    }
}
