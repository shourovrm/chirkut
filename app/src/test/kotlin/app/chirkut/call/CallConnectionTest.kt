package app.chirkut.call

import org.junit.Assert.assertEquals
import org.junit.Test

private const val START = 1_000L

/** A call that loses its connection waits for it to come back before it ends. */
class CallConnectionTest {
    private val connected = CallConnection(CallPhase.Connected)

    @Test
    fun anAnsweredCallConnectsWhenSoundFlows() {
        val call = CallConnection(CallPhase.Ringing)
            .on(CallEvent.Answered, START)
            .on(CallEvent.MediaConnected, START)

        assertEquals(CallPhase.Connected, call.phase)
    }

    @Test
    fun aCallRingsOnlyOnceTheOtherPhoneSaysSo() {
        val calling = CallConnection(CallPhase.Calling)

        assertEquals(CallPhase.Ringing, calling.on(CallEvent.Rang, START).phase)
        assertEquals(CallPhase.Connecting, calling.on(CallEvent.Answered, START).phase)
    }

    @Test
    fun aLateRingingStepDoesNotTakeACallBack() {
        assertEquals(connected, connected.on(CallEvent.Rang, START))
    }

    @Test
    fun aLostConnectionIsReconnectingNotEnded() {
        val call = connected.on(CallEvent.MediaLost, START)

        assertEquals(CallPhase.Reconnecting, call.phase)
        assertEquals(START, call.reconnectingSince)
    }

    @Test
    fun theCallContinuesWhenTheConnectionReturnsInTime() {
        val call = connected
            .on(CallEvent.MediaLost, START)
            .on(CallEvent.MediaConnected, START + RECONNECT_GRACE_MILLIS - 1)

        assertEquals(CallConnection(CallPhase.Connected), call)
    }

    @Test
    fun theCallEndsWhenTheConnectionStaysLostPastTheGraceTime() {
        val lost = connected.on(CallEvent.MediaLost, START)

        val waiting = lost.on(CallEvent.Tick, START + RECONNECT_GRACE_MILLIS - 1)
        val given = lost.on(CallEvent.Tick, START + RECONNECT_GRACE_MILLIS)

        assertEquals(CallPhase.Reconnecting, waiting.phase)
        assertEquals(CallPhase.Ended, given.phase)
        assertEquals(EndReason.ConnectionLost, given.endReason)
    }

    @Test
    fun hangingUpEndsTheCallFromAnyPhase() {
        for (phase in listOf(CallPhase.Ringing, CallPhase.Connecting, CallPhase.Connected)) {
            val ended = CallConnection(phase).on(CallEvent.HungUp, START)

            assertEquals(CallPhase.Ended, ended.phase)
            assertEquals(EndReason.HungUp, ended.endReason)
        }
    }

    @Test
    fun anEndedCallStaysEnded() {
        val ended = connected.on(CallEvent.HungUp, START)

        assertEquals(ended, ended.on(CallEvent.MediaConnected, START))
    }
}
