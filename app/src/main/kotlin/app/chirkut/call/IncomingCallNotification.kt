package app.chirkut.call

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import app.chirkut.MainActivity
import app.chirkut.R

/** The action of the intent that opens the app on the call that is ringing. */
const val ACTION_SHOW_CALL = "app.chirkut.call.SHOW_CALL"

/** The action of the intent that opens the app and answers the ringing call. */
const val ACTION_ANSWER_CALL = "app.chirkut.call.ANSWER_CALL"

private const val SHOW_REQUEST = 0
private const val ANSWER_REQUEST = 1

private const val TAG = "IncomingCall"
private const val CHANNEL_ID = "incoming_call"
internal const val INCOMING_NOTIFICATION_ID = 2

/** What a tap on the notification of a call does: open the app on the call. */
fun showCallIntent(context: Context): PendingIntent =
    openApp(context, ACTION_SHOW_CALL, SHOW_REQUEST)

private fun openApp(context: Context, action: String, requestCode: Int): PendingIntent {
    val intent = Intent(context, MainActivity::class.java)
        .setAction(action)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    return PendingIntent.getActivity(context, requestCode, intent, PendingIntent.FLAG_IMMUTABLE)
}

/** The high-priority notification of an incoming call, which opens over the lock screen. */
class IncomingCallNotification(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    /**
     * Shows the notification through the call service, so that the phone does not stop the
     * app while it rings. Where Android refuses the service, the notification stands alone.
     */
    fun show(party: CallPerson, video: Boolean) {
        createChannel()
        val notification = build(party, video)
        try {
            CallService.ring(context, notification)
        } catch (refused: IllegalStateException) {
            Log.w(TAG, "The call rings without its service", refused)
            manager.notify(INCOMING_NOTIFICATION_ID, notification)
        }
    }

    fun cancel() {
        CallService.stopRinging(context)
        manager.cancel(INCOMING_NOTIFICATION_ID)
    }

    private fun createChannel() {
        // The app plays its own tone, so the channel is silent.
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.call_incoming_channel),
            NotificationManager.IMPORTANCE_HIGH
        )
        channel.setSound(null, null)
        channel.enableVibration(false)
        manager.createNotificationChannel(channel)
    }

    private fun build(party: CallPerson, video: Boolean): Notification {
        val kind = if (video) R.string.action_video_call else R.string.call_voice
        val caller = Person.Builder().setName(party.name).setImportant(true).build()
        // The call style gives the notification Android's own Answer and Decline buttons.
        val buttons = NotificationCompat.CallStyle.forIncomingCall(
            caller,
            CallService.hangUpIntent(context),
            openApp(context, ACTION_ANSWER_CALL, ANSWER_REQUEST)
        )
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_call_filled)
            .setContentTitle(party.name)
            .setContentText(context.getString(kind))
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .setTimeoutAfter(RING_MILLIS)
            .setContentIntent(showCallIntent(context))
            .setFullScreenIntent(showCallIntent(context), true)
            .setStyle(buttons)
            .build()
    }
}
