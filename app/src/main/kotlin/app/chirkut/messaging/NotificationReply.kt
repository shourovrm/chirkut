package app.chirkut.messaging

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import app.chirkut.ChirkutApplication
import app.chirkut.R
import app.chirkut.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val TAG = "NotificationReply"
private const val KEY_REPLY = "reply"
private const val EXTRA_CHAT = "chatId"
private const val EXTRA_NOTIFICATION = "notificationId"

/** The Reply button of a message notification: a text field that sends into the chat. */
fun replyAction(context: Context, chatId: String, notificationId: Int): NotificationCompat.Action {
    val intent = Intent(context, ReplyReceiver::class.java)
        .putExtra(EXTRA_CHAT, chatId)
        .putExtra(EXTRA_NOTIFICATION, notificationId)
    // Mutable: the system writes the typed text into the intent.
    val pending = PendingIntent.getBroadcast(
        context,
        notificationId,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
    )
    val label = context.getString(R.string.conversation_reply)
    val input = RemoteInput.Builder(KEY_REPLY).setLabel(label).build()
    return NotificationCompat.Action.Builder(R.drawable.ic_reply, label, pending)
        .addRemoteInput(input)
        .setAllowGeneratedReplies(false)
        .build()
}

/**
 * Sends what was typed under a notification, marks the chat as seen as opening it would,
 * and removes the notification. Android 15 and later keep it instead, showing the reply,
 * until it is swiped away. The process may be cold, so the community is loaded first.
 */
class ReplyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val text = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(KEY_REPLY)
            ?.toString()?.trim()
        val chatId = intent.getStringExtra(EXTRA_CHAT)
        if (text.isNullOrEmpty() || chatId == null) return
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION, 0)
        val app = context.applicationContext as ChirkutApplication
        val finished = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                reply(app, chatId, text)
            } finally {
                NotificationManagerCompat.from(app).cancel(notificationId)
                finished.finish()
            }
        }
    }

    private suspend fun reply(app: ChirkutApplication, chatId: String, text: String) {
        app.community.resume()
        val chats = ChatServices.current
        if (chats == null) {
            Log.w(TAG, "a reply came while no community is open")
            return
        }
        chats.sendText(chatId, TextToSend(text, replyTo = null, link = null))
        val newest = chats.markSeen(chatId)
        val readMarks = SettingsRepository(app.database.settings()).settings.first().readMarks
        if (newest != null && readMarks) chats.sendReadMark(chatId, newest)
    }
}
