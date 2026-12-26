package app.chirkut.ui.conversation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import app.chirkut.media.StoredAttachment
import app.chirkut.media.VoicePlayer
import app.chirkut.media.VoiceRecorder
import app.chirkut.messaging.newId
import app.chirkut.storage.CallHistoryEntry
import app.chirkut.ui.chats.formatClock
import kotlinx.coroutines.CoroutineScope

/** Everything the conversation screen changes while it is open. */
class ConversationState(
    initialMessages: List<ChatMessage>,
    val scope: CoroutineScope,
    val link: ChatLink? = null
) {
    val messages = initialMessages.toMutableStateList()

    /** The calls with the person of the chat. Empty in a group. */
    var calls by mutableStateOf(emptyList<CallHistoryEntry>())
    var selectedIds by mutableStateOf(emptySet<String>())
        private set
    var linkToOpen by mutableStateOf<String?>(null)
    var fileToOpen by mutableStateOf<FileContent?>(null)
    var confirmingDelete by mutableStateOf(false)
    var replyingTo by mutableStateOf<Quote?>(null)
    var draftPhoto by mutableStateOf<StoredAttachment?>(null)

    /** A photo or video picked as a file, until the person says how to send it. */
    var fileToCheck by mutableStateOf<StoredAttachment?>(null)
    var attaching by mutableStateOf(false)
    var writingPoll by mutableStateOf(false)
    var usingCamera by mutableStateOf(false)

    /** The own message whose Info sheet is open. */
    var infoFor by mutableStateOf<String?>(null)

    /** True while a picked video is being made ready to send. */
    var preparingVideo by mutableStateOf(false)

    /** Set when a video was cut to fit: how many minutes were kept. The screen shows it once. */
    var keptMinutes by mutableStateOf<Int?>(null)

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

    fun toggle(id: String) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    fun clearSelection() {
        selectedIds = emptySet()
    }

    fun send(text: String) {
        deliver(OutText(text, replyingTo))
        replyingTo = null
    }

    /** Adds a message to a sample chat. A real chat shows what its ChatService stores. */
    fun append(content: MessageContent) {
        messages += ChatMessage(newId(), null, formatClock(System.currentTimeMillis()), content)
    }

    /** Replaces the list with what the ChatService stores. */
    fun showMessages(shown: List<ChatMessage>) {
        messages.clear()
        messages.addAll(shown)
    }

    fun replyToSelected() {
        val message = messages.firstOrNull { it.id in selectedIds } ?: return
        replyingTo = Quote(message.sender?.name, message.content.copyText(), message.id)
        clearSelection()
    }

    /** The photos and videos among the selected messages. */
    fun selectedMedia(): List<MessageContent> = messages
        .filter { it.id in selectedIds }
        .map { it.content }
        .filter { it is PhotoContent || it is VideoContent }

    fun selectedText(): String {
        val lines = mutableListOf<String>()
        for (message in messages) {
            if (message.id in selectedIds) lines += message.content.copyText()
        }
        return lines.filter { it.isNotEmpty() }.joinToString(separator = "\n")
    }

    /** Stops a recording and a playing voice note, when the screen closes. */
    fun release() {
        recorder.cancel()
        player.stop()
    }
}
