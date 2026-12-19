package app.chirkut.messaging

import app.chirkut.storage.ChirkutDatabase

/** Where sealed files are opened to, inside the app's own files. */
internal const val CHAT_FILES = "chat-files"

/**
 * The ChatService of the community that is shown. Communities sets it. Screens show the sample
 * chats while it is null.
 */
object ChatServices {
    @Volatile
    var current: ChatService? = null
}

/** The MessagingStore for the session's Messenger. contacts is the member table's lookup. */
fun ChirkutDatabase.roomMessagingStore(contacts: suspend (ByteArray) -> Contact?) =
    RoomMessagingStore(this, contacts)
