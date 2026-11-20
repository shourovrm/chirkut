package app.chirkut.ui.conversation

import androidx.annotation.StringRes
import app.chirkut.R
import java.io.File

/** Who wrote a message. A message with no sender is the reader's own. */
data class Sender(val name: String, val colorIndex: Int)

data class PollOption(val text: String, val votes: Int, val ownVote: Boolean = false)

sealed interface MessageContent

data class TextContent(val text: String) : MessageContent

/** A photo with an optional caption. file is null for sample photos, which have no picture. */
data class PhotoContent(val caption: String?, val file: File? = null) : MessageContent

data class FileContent(val name: String, val details: String, val file: File? = null) :
    MessageContent

data class VoiceContent(
    val duration: String,
    val waveform: List<Float>,
    val file: File? = null
) : MessageContent

data class PollContent(val question: String, val options: List<PollOption>) : MessageContent

data class LinkContent(val title: String, val site: String, val address: String) : MessageContent

/** The message that a reply answers. A null author is the reader. */
data class Quote(val author: String?, val text: String)

data class ReplyContent(val quote: Quote, val text: String) : MessageContent

/** What a sender sees of an own message: one tick when sent, two when the other side read it. */
enum class Delivery { Sent, Read }

data class ChatMessage(
    val id: Int,
    val sender: Sender?,
    val time: String,
    val content: MessageContent,
    val delivery: Delivery = Delivery.Sent
)

/** The choices of the disappearing messages picker, in the order they are listed. */
enum class DisappearAfter(@StringRes val label: Int) {
    Off(R.string.conversation_after_off),
    Hour(R.string.conversation_after_hour),
    Day(R.string.conversation_after_day),
    Week(R.string.conversation_after_week),
    Month(R.string.conversation_after_month),
    Quarter(R.string.conversation_after_quarter),
    Other(R.string.conversation_after_other);

    /** Off and Other name no time, so the chat shows no line about it. */
    val hasTime: Boolean get() = this != Off && this != Other
}
