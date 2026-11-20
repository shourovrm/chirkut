package app.chirkut.ui.conversation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import app.chirkut.media.StoredAttachment
import app.chirkut.media.VoicePlayer
import app.chirkut.media.VoiceRecorder
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val TimeFormat = DateTimeFormatter.ofPattern("H:mm")

/** The time of day as shown on a message. */
fun currentTime(): String = LocalTime.now().format(TimeFormat)

/** Everything the conversation screen changes while it is open. */
class ConversationState(initialMessages: List<ChatMessage>) {
    val messages = initialMessages.toMutableStateList()
    var selectedIds by mutableStateOf(emptySet<Int>())
        private set
    var linkToOpen by mutableStateOf<String?>(null)
    var fileToOpen by mutableStateOf<FileContent?>(null)
    var confirmingDelete by mutableStateOf(false)
    var replyingTo by mutableStateOf<Quote?>(null)
    var draftPhoto by mutableStateOf<StoredAttachment?>(null)
    var attaching by mutableStateOf(false)
    var writingPoll by mutableStateOf(false)

    /** A line for the snackbar, as a string resource id. The screen shows it and clears it. */
    var notice by mutableStateOf<Int?>(null)
    val recorder = VoiceRecorder()
    val player = VoicePlayer()

    val selecting: Boolean get() = selectedIds.isNotEmpty()

    fun tap(message: ChatMessage) {
        if (selecting) {
            toggle(message.id)
            return
        }
        when (val content = message.content) {
            is LinkContent -> linkToOpen = content.address
            is FileContent -> fileToOpen = content
            else -> Unit
        }
    }

    fun toggle(id: Int) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    fun clearSelection() {
        selectedIds = emptySet()
    }

    fun send(text: String) {
        val quote = replyingTo
        if (quote == null) {
            append(TextContent(text))
            return
        }
        append(ReplyContent(quote, text))
        replyingTo = null
    }

    fun append(content: MessageContent) {
        val id = (messages.maxOfOrNull { it.id } ?: 0) + 1
        messages += ChatMessage(id, null, currentTime(), content)
    }

    fun replyToSelected() {
        val message = messages.firstOrNull { it.id in selectedIds } ?: return
        replyingTo = Quote(message.sender?.name, textOf(message.content))
        clearSelection()
    }

    fun deleteSelected() {
        messages.removeAll { it.id in selectedIds }
        clearSelection()
    }

    fun selectedText(): String {
        val lines = mutableListOf<String>()
        for (message in messages) {
            if (message.id in selectedIds) lines += textOf(message.content)
        }
        return lines.filter { it.isNotEmpty() }.joinToString(separator = "\n")
    }

    /** Stops a recording and a playing voice note, when the screen closes. */
    fun release() {
        recorder.cancel()
        player.stop()
    }
}

private fun textOf(content: MessageContent): String = when (content) {
    is TextContent -> content.text
    is ReplyContent -> content.text
    is PhotoContent -> content.caption.orEmpty()
    is FileContent -> content.name
    is VoiceContent -> ""
    is PollContent -> content.question
    is LinkContent -> content.address
}
