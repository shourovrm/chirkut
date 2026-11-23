package app.chirkut.messaging

import app.chirkut.community.Session
import app.chirkut.media.FileVault
import app.chirkut.storage.ChirkutDatabase
import java.io.File

internal const val CHAT_FILES = "chat-files"

/**
 * The ChatService of the running app. The code that sets ChirkutApplication.session sets it
 * too, and clears it when the member leaves the community. Screens show the sample chats
 * while it is null.
 */
object ChatServices {
    @Volatile
    var current: ChatService? = null
}

/** The tables of the chats, taken from the database. */
fun ChirkutDatabase.chatStorage() = ChatStorage(
    chatDao(),
    chatMemberDao(),
    messageDao(),
    voteDao(),
    keyPackageDao()
)

/** The MessagingStore for the session's Messenger. contacts is the member table's lookup. */
fun ChirkutDatabase.roomMessagingStore(contacts: suspend (ByteArray) -> Contact?) =
    RoomMessagingStore(chatDao(), chatMemberDao(), messageDao(), keyPackageDao(), contacts)

/** Where sealed files are opened to, inside the app's own files. */
fun chatVault(filesDir: File, session: Session) =
    FileVault(File(filesDir, CHAT_FILES), session.server)
