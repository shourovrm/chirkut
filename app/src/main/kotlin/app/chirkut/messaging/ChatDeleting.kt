package app.chirkut.messaging

import android.util.Log
import app.chirkut.storage.ChatKind
import app.chirkut.storage.ChatListRow
import app.chirkut.storage.StoredMessage
import java.io.File
import kotlinx.coroutines.flow.first
import org.json.JSONException

private const val TAG = "ChatDeleting"

// An id comes from the sender and names a folder that is deleted here, as in media/FileVault.
private val fileIdPattern = Regex("""[\w-]{1,64}""")

/**
 * Deletes a chat from this phone, with the copies of its files in [folder]. A group is left
 * first. Throws as leaveGroup does.
 */
suspend fun ChatService.deleteChat(chat: ChatListRow, folder: File) {
    val fileIds = fileIdsIn(storage.messages.observe(chat.id).first())
    if (chat.kind == ChatKind.Group) {
        leaveGroup(chat.id)
    } else {
        storage.clear(chat.id, chat.facts.personKey)
    }
    for (fileId in fileIds) File(folder, fileId).deleteRecursively()
}

/** The ids of the files the messages carry, without any that could name another folder. */
internal fun fileIdsIn(messages: List<StoredMessage>): List<String> = messages
    .mapNotNull { fileOf(it)?.fileId }
    .filter { fileIdPattern.matches(it) }

private fun fileOf(message: StoredMessage): SealedFile? {
    val item = message.body.contentJson.encodeToByteArray()
    return when (val content = readableContent(message.id, item)) {
        is PhotoBody -> content.file
        is FileBody -> content.file
        is VoiceBody -> content.file
        is VideoBody -> content.file
        else -> null
    }
}

// A message that no longer reads has no file that can be found.
private fun readableContent(messageId: String, json: ByteArray): Content? = try {
    decodeContent(json)
} catch (unreadable: JSONException) {
    Log.w(TAG, "message $messageId is not readable", unreadable)
    null
}
