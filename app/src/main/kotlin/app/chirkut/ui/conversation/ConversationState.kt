package app.chirkut.ui.conversation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val TimeFormat = DateTimeFormatter.ofPattern("H:mm")

/** Everything the conversation screen changes while it is open. */
class ConversationState(initialMessages: List<ChatMessage>) {
    val messages = initialMessages.toMutableStateList()
    var selectedIds by mutableStateOf(emptySet<Int>())
        private set
    var linkToOpen by mutableStateOf<String?>(null)
    var fileToOpen by mutableStateOf<String?>(null)
    var confirmingDelete by mutableStateOf(false)

    val selecting: Boolean get() = selectedIds.isNotEmpty()

    fun tap(message: ChatMessage) {
        if (selecting) {
            toggle(message.id)
            return
        }
        when (val content = message.content) {
            is LinkContent -> linkToOpen = content.address
            is FileContent -> fileToOpen = content.name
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
        val id = (messages.maxOfOrNull { it.id } ?: 0) + 1
        messages += ChatMessage(id, null, LocalTime.now().format(TimeFormat), TextContent(text))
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
}

private fun textOf(content: MessageContent): String = when (content) {
    is TextContent -> content.text
    is PhotoContent -> content.caption.orEmpty()
    is FileContent -> content.name
    is VoiceContent -> ""
    is PollContent -> content.question
    is LinkContent -> content.address
}
