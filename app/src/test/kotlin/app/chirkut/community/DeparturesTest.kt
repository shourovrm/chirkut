package app.chirkut.community

import app.chirkut.storage.MemberProfile
import app.chirkut.storage.MemberRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private fun record(key: String, standing: Standing) =
    MemberRecord(key, MemberProfile(key, "", null), standing.name, null, false)

class DeparturesTest {
    private val own = record("own", Standing.Member)
    private val rina = record("rina", Standing.Admin)
    private val tanvir = record("tanvir", Standing.Member)
    private val waiting = record("waiting", Standing.Waiting)

    @Test
    fun aMemberNoLongerListedHasLeft() {
        val previous = listOf(own, rina, tanvir)

        assertEquals(listOf("tanvir"), departedMembers(previous, listOf(own, rina), "own"))
    }

    @Test
    fun aDeclinedPersonAndThisMemberNeverCountAsLeft() {
        val previous = listOf(own, rina, waiting)

        assertTrue(departedMembers(previous, listOf(rina), "own").isEmpty())
    }

    @Test
    fun theSmallestKeyOfThoseStayingTakesTheOthersOut() {
        assertTrue(takesOut("a1", listOf("c3", "a1", "b2")))
        assertFalse(takesOut("b2", listOf("c3", "a1", "b2")))
    }
}
