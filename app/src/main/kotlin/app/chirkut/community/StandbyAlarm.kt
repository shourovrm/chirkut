package app.chirkut.community

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart

// How often a quiet line is asked whether it still lives. Shorter costs battery, because each
// check wakes the processor and the radio. Longer lets a dead line go unnoticed for longer.
const val TICK_MILLIS = 240_000L

/**
 * The clock of "Stay connected". A coroutine's delay does not advance while the processor
 * sleeps, so the ticks come from an alarm, which wakes it.
 */
class StandbyAlarm : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        StandbyWakeLock(context).forHandover()
        ticked.tryEmit(Unit)
    }

    companion object {
        private val ticked = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

        /** Emits about every [TICK_MILLIS] for as long as it is collected. */
        fun ticks(context: Context): Flow<Unit> = ticked
            .onStart { arm(context) }
            // An alarm rings once, so it is set again after each tick.
            .onEach { arm(context) }
            .onCompletion { alarmsOf(context).cancel(tickIntent(context)) }

        // An app that is free from battery optimisation may set exact alarms without asking
        // for a permission. Where Android says otherwise, the tick may come later.
        private fun arm(context: Context) {
            val alarms = alarmsOf(context)
            val type = AlarmManager.ELAPSED_REALTIME_WAKEUP
            val due = SystemClock.elapsedRealtime() + TICK_MILLIS
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
                alarms.setExactAndAllowWhileIdle(type, due, tickIntent(context))
            } else {
                alarms.setAndAllowWhileIdle(type, due, tickIntent(context))
            }
        }

        private fun alarmsOf(context: Context) =
            context.getSystemService(AlarmManager::class.java)

        private fun tickIntent(context: Context) = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, StandbyAlarm::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
    }
}
