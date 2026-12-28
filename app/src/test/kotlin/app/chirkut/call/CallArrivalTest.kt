package app.chirkut.call

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val FRESH = 2_000L

/** Which offers ring, which find the phone busy, and which are noted as missed. */
class CallArrivalTest {
    @Test
    fun aFreshOfferRings() {
        val arrival = offerArrival(FRESH, inCall = false, metBefore = false)

        assertEquals(OfferArrival.Ring, arrival)
    }

    @Test
    fun aFreshOfferDuringAnotherCallFindsThePhoneBusy() {
        val arrival = offerArrival(FRESH, inCall = true, metBefore = false)

        assertEquals(OfferArrival.Busy, arrival)
    }

    @Test
    fun anOfferAsOldAsTheRingingTimeIsLate() {
        val arrival = offerArrival(RING_MILLIS, inCall = false, metBefore = false)

        assertEquals(OfferArrival.Late, arrival)
    }

    @Test
    fun aStaleOfferDuringAnotherCallIsLateAndNotBusy() {
        val arrival = offerArrival(RING_MILLIS, inCall = true, metBefore = false)

        assertEquals(OfferArrival.Late, arrival)
    }

    @Test
    fun theSameStaleCallCountsOnce() {
        val met = mutableSetOf<String>()
        val arrivals = List(2) {
            offerArrival(RING_MILLIS, inCall = false, metBefore = !met.add("call"))
        }

        assertEquals(listOf(OfferArrival.Late, OfferArrival.Ignore), arrivals)
    }

    @Test
    fun aLateCallKeepsItsTimeAndKind() {
        val caller = CallPerson(byteArrayOf(1), "Rina")

        val entry = missedCall(caller, atMillis = 1_000, video = true)

        assertTrue(entry.kind.video)
        assertTrue(entry.timing.missed)
        assertEquals(1_000L, entry.timing.startedAtMillis)
    }

    @Test
    fun onlyAnOfferWithAVideoLineIsAVideoCall() {
        assertTrue(SignalMessage.Offer("m=audio 9\r\nm=video 9").hasVideo)
        assertFalse(SignalMessage.Offer("m=audio 9").hasVideo)
    }
}
