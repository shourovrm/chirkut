package app.chirkut.community

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import app.chirkut.MainActivity
import app.chirkut.R

private const val TAG = "StandbyService"
private const val CHANNEL_ID = "standby"

// CallService has 1 and the incoming call 2.
private const val NOTIFICATION_ID = 3

/**
 * Keeps the process alive for "Stay connected", with a silent ongoing notification. It does
 * nothing else: StandbyConnection holds the lines.
 */
class StandbyService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.standby_channel),
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    // Sticky, so that Android starts it again after it ended the process to free memory.
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification(), types())
        } catch (refused: IllegalStateException) {
            Log.w(TAG, "Android refused to keep the app running from the background", refused)
            stopSelf()
            return START_NOT_STICKY
        }
        inForeground = true
        // It was stopped before it could show its notification.
        if (stopRequested) stopSelf()
        return START_STICKY
    }

    override fun onDestroy() {
        inForeground = false
        super.onDestroy()
    }

    private fun types(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }

    private fun notification(): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_chat_filled)
            .setContentTitle(getString(R.string.standby_notification))
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setContentIntent(open)
            .build()
    }

    companion object {
        @Volatile
        private var stopRequested = false

        @Volatile
        private var inForeground = false

        /** Android refuses this from the background in some states; that is only logged. */
        fun start(context: Context) {
            stopRequested = false
            try {
                val intent = Intent(context, StandbyService::class.java)
                ContextCompat.startForegroundService(context, intent)
            } catch (refused: IllegalStateException) {
                Log.w(TAG, "Android refused to start the service from the background", refused)
            }
        }

        // Android ends the app when a service is stopped before it has shown its notification,
        // so one that is still starting stops itself.
        fun stop(context: Context) {
            stopRequested = true
            if (inForeground) context.stopService(Intent(context, StandbyService::class.java))
        }
    }
}
