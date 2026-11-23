package app.chirkut.call

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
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

private const val CHANNEL_ID = "incoming_call"
private const val NOTIFICATION_ID = 2

/** The high-priority notification of an incoming call, which opens over the lock screen. */
class IncomingCallNotification(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    fun show(party: CallPerson, video: Boolean) {
        // The app plays its own tone, so the channel is silent.
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.call_incoming_channel),
            NotificationManager.IMPORTANCE_HIGH
        )
        channel.setSound(null, null)
        channel.enableVibration(false)
        manager.createNotificationChannel(channel)
        val kind = if (video) R.string.action_video_call else R.string.call_voice
        val caller = Person.Builder().setName(party.name).setImportant(true).build()
        // The call style gives the notification Android's own Answer and Decline buttons.
        val buttons = NotificationCompat.CallStyle.forIncomingCall(
            caller,
            CallService.hangUpIntent(context),
            openApp(ACTION_ANSWER_CALL, ANSWER_REQUEST)
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_call_filled)
            .setContentTitle(party.name)
            .setContentText(context.getString(kind))
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .setTimeoutAfter(RING_MILLIS)
            .setContentIntent(openApp(ACTION_SHOW_CALL, SHOW_REQUEST))
            .setFullScreenIntent(openApp(ACTION_SHOW_CALL, SHOW_REQUEST), true)
            .setStyle(buttons)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    fun cancel() = manager.cancel(NOTIFICATION_ID)

    private fun openApp(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .setAction(action)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(context, requestCode, intent, PendingIntent.FLAG_IMMUTABLE)
    }
}
