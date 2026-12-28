package app.chirkut.community

import android.content.Context
import android.os.PowerManager

private const val TAG = "chirkut:standby"

// Long enough for a visit that collects a backlog; the lock gives itself up after that.
private const val WORK_MILLIS = 60_000L

// Long enough for the coroutine that was signalled to run and take its own lock.
private const val HANDOVER_MILLIS = 2_000L

/**
 * Keeps the processor awake around single pieces of work, never for as long as a line is open.
 * Each call has a lock of its own, so that pieces that overlap do not release each other's.
 */
class StandbyWakeLock(context: Context) {
    private val power = context.getSystemService(PowerManager::class.java)

    suspend fun <T> during(work: suspend () -> T): T {
        val lock = newLock()
        lock.acquire(WORK_MILLIS)
        try {
            return work()
        } finally {
            if (lock.isHeld) lock.release()
        }
    }

    /**
     * For a signal that reaches a coroutine on another thread: the processor may go back to
     * sleep before that coroutine runs.
     */
    fun forHandover() = newLock().acquire(HANDOVER_MILLIS)

    private fun newLock() = power
        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, TAG)
        .apply { setReferenceCounted(false) }
}
