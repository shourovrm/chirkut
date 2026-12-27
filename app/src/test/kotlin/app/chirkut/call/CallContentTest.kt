package app.chirkut.call

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val CALL_ID = "9f2c4a7b0d1e4c33a5b6e7f801234567"
private const val SENT_AT = 1_700_000_000_000L
private const val OFFER = "v=0\r\nm=audio 9 UDP/TLS/RTP/SAVPF 111\r\n"

/** Needs org.json on the unit-test classpath; the phone's own copy is a stub there. */
class CallContentTest {
    private fun roundTrip(signal: SignalMessage): CallContent {
        val bytes = encodeCallContent(CallContent(CALL_ID, signal, SENT_AT))
        return decodeCallContent(bytes)
    }

    @Test
    fun anOfferKeepsItsDescription() {
        val read = roundTrip(SignalMessage.Offer(OFFER))

        assertEquals(CALL_ID, read.callId)
        assertEquals(SENT_AT, read.sentAtMillis)
        assertEquals(SignalMessage.Offer(OFFER), read.signal)
    }

    @Test
    fun anAnswerKeepsItsDescription() {
        assertEquals(SignalMessage.Answer("v=0"), roundTrip(SignalMessage.Answer("v=0")).signal)
    }

    @Test
    fun aCandidateKeepsItsParts() {
        val candidate = SignalMessage.Candidate(
            "0",
            1,
            "candidate:1 1 udp 2122 10.0.0.2 5 typ host"
        )

        assertEquals(candidate, roundTrip(candidate).signal)
    }

    @Test
    fun aCandidateWithoutAMediaIdStaysWithout() {
        val candidate = SignalMessage.Candidate(null, 0, "candidate:2 1 tcp 15 10.0.0.2 9 typ host")

        assertEquals(candidate, roundTrip(candidate).signal)
    }

    @Test
    fun anOfferKeepsWhoElseIsInTheCall() {
        val offer = SignalMessage.Offer(OFFER, listOf("0a1b", "2c3d"))

        assertEquals(offer, roundTrip(offer).signal)
    }

    @Test
    fun membersKeepTheirKeysInOrder() {
        val members = SignalMessage.Members(listOf("0a1b", "2c3d", "4e5f"))

        assertEquals(members, roundTrip(members).signal)
    }

    @Test
    fun theMicrophoneStepSaysWhetherItIsOff() {
        val off = SignalMessage.Microphone(muted = true)
        val on = SignalMessage.Microphone(muted = false)

        assertEquals(off, roundTrip(off).signal)
        assertEquals(on, roundTrip(on).signal)
    }

    @Test
    fun hangUpAndDeclineAreTheirOwnSteps() {
        assertEquals(SignalMessage.Ringing, roundTrip(SignalMessage.Ringing).signal)
        assertEquals(SignalMessage.HangUp, roundTrip(SignalMessage.HangUp).signal)
        assertEquals(SignalMessage.Decline, roundTrip(SignalMessage.Decline).signal)
    }

    @Test
    fun anOfferKeepsWhoStartedTheCall() {
        val offer = SignalMessage.Offer(OFFER, listOf("0a1b"), starter = "2c3d")

        assertEquals(offer, roundTrip(offer).signal)
    }

    @Test
    fun endForEveryoneIsAHangUpForAnOlderVersion() {
        val content = CallContent(CALL_ID, SignalMessage.EndForEveryone, SENT_AT)
        val text = encodeCallContent(content).decodeToString()

        assertTrue(text.contains("\"step\":\"hangup\""))
        assertEquals(SignalMessage.EndForEveryone, roundTrip(content.signal).signal)
    }

    @Test
    fun theContentCarriesTheFieldsOfDocsMessaging() {
        val text = encodeCallContent(CallContent(CALL_ID, SignalMessage.HangUp, SENT_AT))
            .decodeToString()

        assertTrue(text.contains("\"kind\":\"call\""))
        assertTrue(text.contains("\"step\":\"hangup\""))
        assertTrue(text.contains("\"call\":\"$CALL_ID\""))
    }

    @Test(expected = IllegalArgumentException::class)
    fun aContentOfAnotherKindIsRefused() {
        decodeCallContent("""{"kind":"text","text":"hi"}""".encodeToByteArray())
    }

    @Test(expected = IllegalArgumentException::class)
    fun anUnknownStepIsRefused() {
        val text = """{"kind":"call","call":"$CALL_ID","at":1,"step":"ring","data":""}"""
        decodeCallContent(text.encodeToByteArray())
    }

    @Test
    fun callIdsAreSixteenBytesOfHex() {
        assertEquals(32, newCallId().length)
    }
}
