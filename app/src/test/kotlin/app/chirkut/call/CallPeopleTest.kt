package app.chirkut.call

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private fun participant(firstByte: Byte, connection: CallConnection) =
    CallParticipant(CallPerson(byteArrayOf(firstByte), "Person $firstByte"), connection)

private val ringing = CallConnection(CallPhase.Ringing)
private val connected = CallConnection(CallPhase.Connected)
private val hungUp = CallConnection(CallPhase.Ended, endReason = EndReason.HungUp)

class CallPeopleTest {
    @Test
    fun theCallStandsAsWellAsItsBestConnection() {
        val people = listOf(participant(1, ringing), participant(2, connected))

        assertEquals(connected, overallConnection(people, lastEnded = null))
    }

    @Test
    fun oneLeavingDoesNotEndTheCallForTheOthers() {
        val people = listOf(participant(1, hungUp), participant(2, connected))

        assertEquals(CallPhase.Connected, overallConnection(people, hungUp).phase)
    }

    @Test
    fun theCallEndsWhenTheLastPersonHasLeft() {
        val declined = CallConnection(CallPhase.Ended, endReason = EndReason.Declined)
        val people = listOf(participant(1, hungUp), participant(2, declined))

        assertEquals(declined, overallConnection(people, lastEnded = declined))
    }

    @Test
    fun aVideoCallHoldsFewerPeopleThanAVoiceCall() {
        val three = listOf<Byte>(1, 2, 3).map { participant(it, connected) }
        val voice = CallState(people = three)

        assertTrue(voice.roomForMore)
        assertFalse(voice.copy(ownVideo = true).roomForMore)
    }

    @Test
    fun someoneWhoLeftNoLongerTakesAPlace() {
        val state = CallState(people = listOf(participant(1, hungUp), participant(2, connected)))

        assertEquals(1, state.others.size)
    }

    @Test
    fun theCallNamesThePersonItStartedWith() {
        val others = listOf(participant(2, connected), participant(1, connected))

        assertEquals("Person 1", personToName(others, byteArrayOf(1))?.name)
    }

    @Test
    fun theCallNamesSomeoneStillInItOnceThatPersonHasLeft() {
        val state = CallState(people = listOf(participant(1, hungUp), participant(2, connected)))

        assertEquals("Person 2", personToName(state.others, byteArrayOf(1))?.name)
    }
}
