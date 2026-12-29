package app.chirkut.messaging

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.net.Uri
import app.chirkut.R

private const val CHANNEL_ID = "messages"

/**
 * The id of the notification channel for messages that plays [sound], which is empty for the
 * phone's own. Android fixes the sound of a channel when it is made, so each sound has its own
 * channel, and the one of the sound before is removed.
 */
fun messageChannel(context: Context, sound: String): String {
    val manager = context.getSystemService(NotificationManager::class.java)
    val id = if (sound.isEmpty()) CHANNEL_ID else "$CHANNEL_ID-${sound.hashCode()}"
    for (channel in manager.notificationChannels) {
        val isOld = channel.id.startsWith(CHANNEL_ID) && channel.id != id
        if (isOld) manager.deleteNotificationChannel(channel.id)
    }
    val name = context.getString(R.string.message_channel)
    val channel = NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH)
    if (sound.isNotEmpty()) channel.setSound(Uri.parse(sound), notificationAudio())
    manager.createNotificationChannel(channel)
    return id
}

private fun notificationAudio() = AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
    .build()
