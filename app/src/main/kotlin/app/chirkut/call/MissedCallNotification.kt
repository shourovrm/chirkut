package app.chirkut.call

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import app.chirkut.R
import app.chirkut.settings.AppSettings
import app.chirkut.settings.NotificationContent
import app.chirkut.ui.openChatIntent

private const val CHANNEL_ID = "missed_call"

/** Tells of a call that nobody took here. A tap opens the chat with the caller. */
class MissedCallNotification(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    /** A later missed call in the same chat replaces the one before. */
    fun show(caller: CallPerson, chatId: String, settings: AppSettings) {
        createChannel()
        val appName = context.getString(R.string.app_name)
        val named = settings.notificationContent != NotificationContent.Nothing
        val notification = builder(if (named) caller.name else appName)
            .setAutoCancel(true)
            .setContentIntent(openChatIntent(context, chatId))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(builder(appName).build())
            .build()
        manager.notify(chatId.hashCode(), notification)
    }

    private fun builder(title: String) = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_call_missed)
        .setContentTitle(title)
        .setContentText(context.resources.getQuantityString(R.plurals.calls_missed, 1))
        .setCategory(NotificationCompat.CATEGORY_MISSED_CALL)
        // A call that rang has made its sound already, and one that arrived too late to ring is
        // old news, so this makes no sound of its own.
        .setSilent(true)

    private fun createChannel() {
        val name = context.getString(R.string.call_missed_channel)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_DEFAULT)
        )
    }
}
