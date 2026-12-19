package app.chirkut.messaging

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.util.Log
import androidx.core.app.NotificationCompat
import app.chirkut.R
import app.chirkut.settings.AppSettings
import app.chirkut.settings.NotificationContent
import app.chirkut.storage.ChatKind
import app.chirkut.storage.StoredChat
import app.chirkut.ui.openChatIntent
import java.time.LocalTime
import org.json.JSONException

private const val TAG = "MessageNotifier"
private const val CHANNEL_ID = "messages"

/** A message that arrived, with the chat it belongs to and the line that stands for it. */
private class Arrival(
    val id: String,
    val chat: StoredChat,
    val senderKey: ByteArray,
    val preview: String
)

/**
 * Shows a notification for each new message, as the saved notification settings allow.
 * Tapping it opens the chat. [communityName] is null when this phone is in one community only.
 */
class MessageNotifier(
    private val context: Context,
    private val chats: ChatService,
    private val communityName: String?
) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    // A message its author took back loses its notification, or never gets one when both
    // came together.
    suspend fun notify(items: List<ChatItem>, settings: AppSettings) {
        val contents = items.mapNotNull { item -> contentOf(item)?.let { item to it } }
        val takenBack = contents.flatMap { (_, content) ->
            (content as? DeleteBody)?.targets.orEmpty()
        }
        for (id in takenBack) manager.cancel(id.hashCode())
        for ((item, content) in contents.filter { (_, content) -> content.id !in takenBack }) {
            val arrival = arrivalOf(item, content) ?: continue
            val alert = alertFor(settings, arrival.chat, LocalTime.now())
            if (alert != MessageAlert.None) show(arrival, settings, alert)
        }
    }

    // Only a message the chat kept notifies: a notice from someone who is not an admin was
    // removed again before this runs.
    private suspend fun arrivalOf(item: ChatItem, content: Content): Arrival? {
        val preview = previewOf(content)
        val chat = chats.storage.chats.chat(item.chatId)
        val kept = chats.storage.messages.byId(content.id) != null
        if (preview == null || chat == null || !kept) return null
        return Arrival(content.id, chat, item.senderKey, preview)
    }

    private fun contentOf(item: ChatItem): Content? = try {
        decodeContent(item.content)
    } catch (unreadable: JSONException) {
        Log.w(TAG, "an item of chat ${item.chatId} is not readable", unreadable)
        null
    }

    private suspend fun show(arrival: Arrival, settings: AppSettings, alert: MessageAlert) {
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.message_channel),
                NotificationManager.IMPORTANCE_HIGH
            )
        )
        val id = arrival.id.hashCode()
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_chat_filled)
            .setContentTitle(titleFor(arrival.chat, settings))
            .setContentText(textFor(arrival, settings))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setSilent(alert == MessageAlert.Silent)
            .setAutoCancel(true)
            .setContentIntent(openChatIntent(context, arrival.chat.id))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(lockScreenVersion())
        if (settings.notificationContent != NotificationContent.Nothing) {
            builder.setSubText(communityName)
        }
        // Only admins post in the announcements chat, so it has nothing to reply to.
        if (arrival.chat.kind != ChatKind.Announcements) {
            builder.addAction(replyAction(context, arrival.chat.id, id))
        }
        manager.notify(id, builder.build())
    }

    // What the lock screen shows: neither who wrote nor what.
    private fun lockScreenVersion() = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_chat_filled)
        .setContentTitle(context.getString(R.string.app_name))
        .setContentText(context.getString(R.string.message_new))
        .build()

    private fun titleFor(chat: StoredChat, settings: AppSettings): String =
        if (settings.notificationContent == NotificationContent.Nothing) {
            context.getString(R.string.app_name)
        } else {
            chat.title
        }

    private suspend fun textFor(arrival: Arrival, settings: AppSettings): String = when {
        settings.notificationContent != NotificationContent.NameAndMessage ->
            context.getString(R.string.message_new)
        arrival.chat.kind == ChatKind.Person -> arrival.preview
        else -> senderPrefix(arrival.senderKey) + arrival.preview
    }

    private suspend fun senderPrefix(senderKey: ByteArray): String =
        chats.members.contact(senderKey)?.name?.let { "$it: " }.orEmpty()

    // Only what is shown in a chat as a message makes a notification.
    private fun previewOf(content: Content): String? = when (content) {
        is TextBody -> content.text
        is PhotoBody -> content.caption ?: context.getString(R.string.media_photo)
        is FileBody -> content.file.name
        is VoiceBody -> context.getString(R.string.conversation_voice_note)
        is PollBody -> content.question
        is NoticeBody -> content.title
        else -> null
    }
}
