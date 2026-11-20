package app.chirkut.call

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import app.chirkut.R

// A call is never longer than four hours; the locks give themselves up after that.
const val MAX_CALL_MILLIS = 14_400_000L

private const val CHANNEL_ID = "call"
private const val NOTIFICATION_ID = 1
private const val ACTION_HANG_UP = "app.chirkut.call.HANG_UP"
private const val WAKE_LOCK_TAG = "chirkut:call"

/**
 * Keeps the app alive while a call runs: a foreground service with an ongoing notification
 * that has a hang-up action, and a partial wake lock so the phone keeps the call going
 * when the screen is off.
 */
class CallService : Service() {
    private val wakeLock by lazy {
        getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.call_notification_channel),
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        wakeLock.acquire(MAX_CALL_MILLIS)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_HANG_UP) {
            hangUp()
            return START_NOT_STICKY
        }
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL
        )
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        if (wakeLock.isHeld) wakeLock.release()
        super.onDestroy()
    }

    // With no call to end, the notification is a leftover and goes away.
    private fun hangUp() {
        val endCall = onHangUpRequested
        if (endCall == null) stopSelf() else endCall()
    }

    private fun notification(): Notification {
        val launch = requireNotNull(packageManager.getLaunchIntentForPackage(packageName))
        val open = PendingIntent.getActivity(this, 0, launch, PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_call_filled)
            .setContentTitle(getString(R.string.call_notification_title))
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setContentIntent(open)
            .addAction(R.drawable.ic_call_end, getString(R.string.call_end), hangUpIntent(this))
            .build()
    }

    companion object {
        /** Set by the call engine for as long as a call runs; the notification's End calls it. */
        @Volatile
        var onHangUpRequested: (() -> Unit)? = null

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, CallService::class.java))
        }

        /** What the End or Decline button of a notification does: ask the running call to end. */
        fun hangUpIntent(context: Context): PendingIntent {
            val intent = Intent(context, CallService::class.java).setAction(ACTION_HANG_UP)
            return PendingIntent.getService(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, CallService::class.java))
        }
    }
}
