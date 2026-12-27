package app.chirkut.call

import app.chirkut.storage.CallFailure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What the history says of a call that nobody took. */
class CallFailureTest {
    @Test
    fun aPhoneThatRangGaveNoAnswer() {
        val failure = failureOf(answered = false, reached = true, waitedMillis = 2_000)

        assertEquals(CallFailure.NoAnswer, failure)
    }

    @Test
    fun aPhoneThatNeverRangWasNotReached() {
        val failure = failureOf(answered = false, reached = false, waitedMillis = RING_MILLIS)

        assertEquals(CallFailure.NotReached, failure)
    }

    @Test
    fun aCallGivenUpAtOnceSaysNothingAboutThePhone() {
        assertNull(failureOf(answered = false, reached = false, waitedMillis = 2_000))
    }

    @Test
    fun anAnsweredCallHasNoFailure() {
        assertNull(failureOf(answered = true, reached = true, waitedMillis = RING_MILLIS))
    }
}
