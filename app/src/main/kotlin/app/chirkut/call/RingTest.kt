package app.chirkut.call

import android.content.Context
import android.os.PowerManager
import app.chirkut.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

// The time a person has to lock the phone before the test rings.
private const val TIME_TO_LOCK_MILLIS = 10_000L

private const val TEST_CALL_ID = "ring-test"
private const val WAKE_LOCK_TAG = "chirkut:ring-test"

/**
 * Rings this phone as an incoming call would, so its owner sees whether calls show while it is
 * locked. Nobody calls: Answer and Decline both end the test.
 */
class RingTest(
    private val context: Context,
    private val alert: CallAlert,
    private val current: MutableStateFlow<CurrentCall?>
) {
    // Without it the locked phone sleeps before the time is up.
    private val awake = context.getSystemService(PowerManager::class.java)
        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)

    /** Rings once the time to lock the phone is over, unless a call is going by then. */
    suspend fun run(services: CallServices, onDecline: () -> Unit) {
        awake.acquire(TIME_TO_LOCK_MILLIS)
        delay(TIME_TO_LOCK_MILLIS)
        if (current.value != null) return
        val caller = CallPerson(ByteArray(0), context.getString(R.string.call_ring_test))
        val ringing = CurrentCall.Ringing(TEST_CALL_ID, caller, video = false)
        current.value = ringing
        CallService.onHangUpRequested = onDecline
        alert.start(ringing, services, callerKnown = true)
        delay(RING_MILLIS)
        if (current.value === ringing) stop()
    }

    /** Ends the test when it rings, and leaves any real call alone. */
    fun stop() {
        val ringing = current.value as? CurrentCall.Ringing
        if (ringing?.callId != TEST_CALL_ID) return
        alert.stop()
        CallService.onHangUpRequested = null
        current.value = null
    }
}
