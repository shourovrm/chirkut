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

private const val ACTION_ANSWER_CALL = "app.chirkut.call.ANSWER_CALL"
private const val EXTRA_CALL_ID = "callId"

private const val SHOW_REQUEST = 0
private const val ANSWER_REQUEST = 1

private const val TAG = "IncomingCall"
private const val CHANNEL_ID = "incoming_call"
internal const val INCOMING_NOTIFICATION_ID = 2

/** What a tap on the notification of a call does: open the app on the call. */
fun showCallIntent(context: Context): PendingIntent = PendingIntent.getActivity(
    context,
    SHOW_REQUEST,
    openApp(context, ACTION_SHOW_CALL),
    PendingIntent.FLAG_IMMUTABLE
)

// Opens the app and answers the call [callId]. The update flag replaces the id of the call before.
private fun answerCallIntent(context: Context, callId: String): PendingIntent =
    PendingIntent.getActivity(
        context,
        ANSWER_REQUEST,
        openApp(context, ACTION_ANSWER_CALL).putExtra(EXTRA_CALL_ID, callId),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

private fun openApp(context: Context, action: String): Intent =
    Intent(context, MainActivity::class.java)
        .setAction(action)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

/**
 * Whether [intent] is a tap on Answer for the call [callId]. Android can start the app again
 * with the intent of an earlier call, which must not answer the one that rings now.
 */
fun answersCall(intent: Intent, callId: String): Boolean =
    intent.action == ACTION_ANSWER_CALL && intent.getStringExtra(EXTRA_CALL_ID) == callId

/** The high-priority notification of an incoming call, which opens over the lock screen. */
class IncomingCallNotification(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    private companion object {
        // Shared by every instance: the ringing screen withdraws what CallAlert posted.
        @Volatile
        var posted = false
    }

    /**
     * Shows the notification through the call service, so that the phone does not stop the
     * app while it rings. Where Android refuses the service, the notification stands alone.
     */
    fun show(ringing: CurrentCall.Ringing) {
        posted = true
        createChannel()
        val notification = build(ringing)
        try {
            CallService.ring(context, notification)
        } catch (refused: IllegalStateException) {
            Log.w(TAG, "The call rings without its service", refused)
            manager.notify(INCOMING_NOTIFICATION_ID, notification)
        }
    }

    /** Posts it again after [cancel]. One that is still up is not posted a second time. */
    fun showIfWithdrawn(ringing: CurrentCall.Ringing) {
        if (!posted) show(ringing)
    }

    fun cancel() {
        posted = false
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

    private fun build(ringing: CurrentCall.Ringing): Notification {
        val party = ringing.party
        val kind = if (ringing.video) R.string.action_video_call else R.string.call_voice
        val caller = Person.Builder().setName(party.name).setImportant(true).build()
        // The call style gives the notification Android's own Answer and Decline buttons.
        val buttons = NotificationCompat.CallStyle.forIncomingCall(
            caller,
            CallService.hangUpIntent(context),
            answerCallIntent(context, ringing.callId)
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
