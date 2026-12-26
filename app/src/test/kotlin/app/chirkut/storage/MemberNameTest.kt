package app.chirkut.storage

import app.chirkut.community.Standing
import org.junit.Assert.assertEquals
import org.junit.Test

private fun member(publishedName: String, marks: MemberMarks) =
    MemberRecord("key", MemberProfile(publishedName, "", null), Standing.Member.name, marks)

class MemberNameTest {
    @Test
    fun aMemberIsShownByTheNameTheyGaveThemselves() {
        assertEquals("Shourov", member("Shourov", MemberMarks()).name)
    }

    @Test
    fun aNameChosenHereStaysWhenTheMemberChangesTheirs() {
        val marks = MemberMarks(customName = "Bhaiya")

        assertEquals("Bhaiya", member("Guest Phone", marks).name)
        assertEquals("Bhaiya", member("Shourov", marks).name)
    }
}
