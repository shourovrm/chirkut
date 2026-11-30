package app.chirkut.call

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import app.chirkut.R

// A call is never longer than four hours; the locks give themselves up after that.
const val MAX_CALL_MILLIS = 14_400_000L

private const val TAG = "CallService"
private const val CHANNEL_ID = "call"
private const val NOTIFICATION_ID = 1
private const val ACTION_HANG_UP = "app.chirkut.call.HANG_UP"
private const val WAKE_LOCK_TAG = "chirkut:call"

private const val EXTRA_INCOMING = "incoming"

/** What the service is there for. */
private enum class CallUse { None, Ringing, Call }

/**
 * Keeps the app alive while a call rings off screen or runs: a foreground service with the
 * notification of the incoming call, or an ongoing one that has a hang-up action. A partial
 * wake lock keeps the call going when the screen is off.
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
        val incoming = intent?.let {
            IntentCompat.getParcelableExtra(it, EXTRA_INCOMING, Notification::class.java)
        }
        if (incoming == null) {
            showCall()
        } else {
            show(INCOMING_NOTIFICATION_ID, incoming, ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL)
        }
        inForeground = true
        // The call ended before the service could show its notification.
        if (use == CallUse.None) stopSelf()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        inForeground = false
        if (wakeLock.isHeld) wakeLock.release()
        super.onDestroy()
    }

    // Android refuses the microphone and the camera when the app has left the screen before
    // the service started. The call then goes on without them while off screen.
    private fun showCall() {
        try {
            show(NOTIFICATION_ID, notification(), callTypes())
        } catch (refused: SecurityException) {
            Log.w(TAG, "The call has no microphone or camera while off screen", refused)
            val phoneCall = ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL
            show(NOTIFICATION_ID, notification(), phoneCall)
        }
    }

    private fun show(id: Int, notification: Notification, types: Int) =
        ServiceCompat.startForeground(this, id, notification, types)

    // Without these types Android silences the microphone and stops the camera once the app
    // has left the screen. It refuses a type whose permission was not given.
    private fun callTypes(): Int {
        var types = ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return types
        if (isAllowed(Manifest.permission.RECORD_AUDIO)) {
            types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        }
        if (isAllowed(Manifest.permission.CAMERA)) {
            types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
        }
        return types
    }

    private fun isAllowed(permission: String) =
        checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    // Declining can start this service only for that. It must not stay behind: Android stops
    // apps that keep a service running in the background.
    private fun hangUp() {
        onHangUpRequested?.invoke()
        if (!inForeground) stopSelf()
    }

    private fun notification(): Notification {
        val open = showCallIntent(this)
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

        @Volatile
        private var use = CallUse.None

        @Volatile
        private var inForeground = false

        fun start(context: Context) {
            use = CallUse.Call
            ContextCompat.startForegroundService(context, Intent(context, CallService::class.java))
        }

        /**
         * Tells Android again what a running call uses. It is a plain start, because Android
         * ends the app when a foreground start is stopped before it is handled.
         */
        fun update(context: Context) {
            if (inForeground) context.startService(Intent(context, CallService::class.java))
        }

        /**
         * Keeps the app alive while a call rings, showing [incoming]. Throws
         * IllegalStateException when Android does not let the app start it from the background.
         */
        fun ring(context: Context, incoming: Notification) {
            use = CallUse.Ringing
            val intent = Intent(context, CallService::class.java)
                .putExtra(EXTRA_INCOMING, incoming)
            ContextCompat.startForegroundService(context, intent)
        }

        /** What the End or Decline button of a notification does: ask the running call to end. */
        fun hangUpIntent(context: Context): PendingIntent {
            val intent = Intent(context, CallService::class.java).setAction(ACTION_HANG_UP)
            return PendingIntent.getService(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        }

        // Android ends the app when a service is stopped before it has shown its notification,
        // so one that is still starting stops itself.
        fun stop(context: Context) {
            use = CallUse.None
            if (inForeground) context.stopService(Intent(context, CallService::class.java))
        }

        /** Stops the service when it is there for a ringing call, and leaves a running call. */
        fun stopRinging(context: Context) {
            if (use == CallUse.Ringing) stop(context)
        }
    }
}
