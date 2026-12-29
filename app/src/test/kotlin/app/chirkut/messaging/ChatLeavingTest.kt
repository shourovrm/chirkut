package app.chirkut.messaging

import app.chirkut.storage.StoredReceipt
import org.junit.Assert.assertEquals
import org.junit.Test

class ChatLeavingTest {
    private fun receipt(memberKey: String, receivedUpTo: Long) =
        StoredReceipt("chat", memberKey, receivedUpTo, readUpTo = 0)

    @Test
    fun theMemberWhosePhoneWasReachedLastTakesTheLeaverOut() {
        val receipts = listOf(receipt("a1", 10), receipt("b2", 30), receipt("c3", 20))

        assertEquals("b2", removerOf(listOf("a1", "b2", "c3"), receipts))
    }

    @Test
    fun someoneWhoIsNoLongerInTheGroupIsNotAsked() {
        assertEquals("a1", removerOf(listOf("a1"), listOf(receipt("a1", 10), receipt("b2", 30))))
    }

    @Test
    fun withoutReceiptsTheSmallestKeyIsAsked() {
        assertEquals("a1", removerOf(listOf("c3", "a1"), emptyList()))
    }

    @Test
    fun nobodyIsAskedInAnEmptyGroup() {
        assertEquals("", removerOf(emptyList(), emptyList()))
    }
}
