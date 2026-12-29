package app.chirkut.messaging

import app.chirkut.call.isWithin
import app.chirkut.settings.AppSettings
import app.chirkut.storage.ChatKind
import app.chirkut.storage.StoredChat
import java.time.LocalTime

/** Turns the notifications of one chat off, or on again. */
suspend fun ChatService.setMuted(chatId: String, muted: Boolean) =
    storage.chats.setMuted(chatId, muted)

enum class MessageAlert { None, Silent, Sound }

/**
 * How a new message in [chat] is announced: not at all when the chat is muted or its kind of
 * notification is off, without sound during quiet hours.
 */
fun alertFor(settings: AppSettings, chat: StoredChat, now: LocalTime): MessageAlert {
    val wanted = when (chat.kind) {
        ChatKind.Person -> settings.notifyMessages
        ChatKind.Group -> settings.notifyGroups
        ChatKind.Announcements -> settings.notifyAnnouncements
        // Nothing arrives in the chat with oneself.
        ChatKind.Self -> false
    }
    if (chat.settings.muted || !wanted) return MessageAlert.None
    val quiet = settings.quietHours && isWithin(now, settings.quietFrom, settings.quietUntil)
    return if (quiet) MessageAlert.Silent else MessageAlert.Sound
}
