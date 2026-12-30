package app.chirkut.community

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import app.chirkut.MainActivity
import app.chirkut.R
import app.chirkut.settings.AppSettings
import app.chirkut.settings.NotificationContent
import app.chirkut.storage.CommunityRecord
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val CHANNEL_ID = "community_deletion"

/** Tells that a community is going to be deleted. A tap opens the app. */
class DeletionNotification(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    /** [deleter] is the name of who deletes it, or null when that is not known. */
    fun show(record: CommunityRecord, deleter: String?, settings: AppSettings) {
        createChannel()
        val title = if (deleter == null) {
            context.getString(R.string.deletion_title_ending, record.name)
        } else {
            context.getString(R.string.deletion_title, deleter, record.name)
        }
        val date = Instant.ofEpochMilli(record.home.deletesAt).atZone(ZoneId.systemDefault())
        val day = DateTimeFormatter.ofPattern("d MMMM").format(date)
        val text = context.getString(R.string.deletion_text, day)
        val appName = context.getString(R.string.app_name)
        val named = settings.notificationContent != NotificationContent.Nothing
        val notification = builder(if (named) title else appName, text)
            .setAutoCancel(true)
            .setContentIntent(openApp())
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(builder(appName, text).build())
            .build()
        manager.notify(record.id.hashCode(), notification)
    }

    private fun builder(title: String, text: String) =
        NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_delete)
            .setContentTitle(title)
            .setContentText(text)

    private fun openApp(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    private fun createChannel() {
        val name = context.getString(R.string.deletion_channel)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_DEFAULT)
        )
    }
}
