package app.chirkut.call

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onSubscription

private const val WAKE_LOCK_TAG = "chirkut:ring-test"

// Long enough to post the notification of the call, whose service then keeps the phone awake.
private const val AWAKE_MILLIS = 10_000L

/**
 * Wakes the ring test when its time is up. A coroutine's delay stands still in a frozen app,
 * which vivo does to an app seconds after it leaves the screen; an alarm does not.
 */
class RingTestAlarm : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Android may let the phone sleep when this returns, before the call rings.
        context.getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
            .acquire(AWAKE_MILLIS)
        due.tryEmit(Unit)
    }

    companion object {
        private val due = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

        /** Returns after [millis], also when the app was frozen meanwhile. */
        suspend fun await(context: Context, millis: Long) {
            due.onSubscription { arm(context, millis) }.first()
        }

        // The same rule as for the alarm of "Stay connected" (community/StandbyAlarm.kt).
        private fun arm(context: Context, millis: Long) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            val type = AlarmManager.ELAPSED_REALTIME_WAKEUP
            val at = SystemClock.elapsedRealtime() + millis
            val alarm = PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, RingTestAlarm::class.java),
                PendingIntent.FLAG_IMMUTABLE
            )
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
                alarms.setExactAndAllowWhileIdle(type, at, alarm)
            } else {
                alarms.setAndAllowWhileIdle(type, at, alarm)
            }
        }
    }
}
