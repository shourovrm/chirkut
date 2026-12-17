package app.chirkut.messaging

import java.util.concurrent.TimeUnit

// The server keeps a file 30 days after its upload. A forwarded copy points at the same file
// while plenty of that time is left, and uploads it again from this phone after.
private const val REUSE_FILE_DAYS = 20L
private val REUSE_FILE_MILLIS = TimeUnit.DAYS.toMillis(REUSE_FILE_DAYS)

/**
 * Sends copies of messages into another chat, oldest first, as new messages of this member.
 * A copy of a reply loses what it answered. Notices and anything else that is not a message
 * of a person are not forwarded. Throws what send and the file vault throw.
 */
suspend fun ChatService.forward(messageIds: List<String>, toChatId: String) {
    val originals = messageIds.mapNotNull { storage.messages.byId(it) }.sortedBy { it.body.sentAt }
    for (original in originals) {
        val content = decodeContent(original.body.contentJson.encodeToByteArray())
        copyOf(content, original.body.sentAt)?.let { send(toChatId, it) }
    }
}

private suspend fun ChatService.copyOf(content: Content, sentAt: Long): Content? {
    val id = newId()
    val at = System.currentTimeMillis()
    return when (content) {
        is TextBody -> content.copy(id = id, at = at, replyTo = null)
        is PollBody -> content.copy(id = id, at = at)
        is PhotoBody -> content.copy(id = id, at = at, file = fileToForward(content.file, sentAt))
        is FileBody -> content.copy(id = id, at = at, file = fileToForward(content.file, sentAt))
        is VoiceBody -> content.copy(id = id, at = at, file = fileToForward(content.file, sentAt))
        is VideoBody -> content.copy(id = id, at = at, file = fileToForward(content.file, sentAt))
        else -> null
    }
}

private suspend fun ChatService.fileToForward(file: SealedFile, sentAt: Long): SealedFile {
    val fresh = System.currentTimeMillis() - sentAt < REUSE_FILE_MILLIS
    // The people of this chat may not know the server of a file from another community.
    return if (fresh && vault.holds(file)) file else vault.upload(vault.open(file))
}
