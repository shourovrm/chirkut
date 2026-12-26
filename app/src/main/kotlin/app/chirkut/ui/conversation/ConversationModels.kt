package app.chirkut.ui.conversation

import androidx.annotation.StringRes
import app.chirkut.R
import app.chirkut.messaging.LinkCard
import app.chirkut.messaging.SealedFile
import java.io.File

/** Who wrote a message. A message with no sender is the reader's own. */
data class Sender(val name: String, val colorIndex: Int)

data class PollOption(val text: String, val votes: Int, val ownVote: Boolean = false)

sealed interface MessageContent

/** A text, with the card of its first link when the sender's phone made one. */
data class TextContent(val text: String, val link: LinkCard? = null) : MessageContent

/**
 * A photo with an optional caption. file is a copy on this phone. remote is a sealed file
 * of the community's server, opened on first use. Sample photos have neither.
 */
data class PhotoContent(
    val caption: String?,
    val file: File? = null,
    val remote: SealedFile? = null
) : MessageContent

/** A video. file and remote are as in PhotoContent; duration is the text shown on it. */
data class VideoContent(
    val duration: String,
    val file: File? = null,
    val remote: SealedFile? = null
) : MessageContent

data class FileContent(
    val name: String,
    val details: String,
    val file: File? = null,
    val remote: SealedFile? = null
) : MessageContent

data class VoiceContent(
    val duration: String,
    val waveform: List<Float>,
    val file: File? = null,
    val remote: SealedFile? = null
) : MessageContent

/** A message of a kind this version cannot show. It is shown as one plain line. */
data class UnknownContent(val kind: String) : MessageContent

data class PollContent(val question: String, val options: List<PollOption>) : MessageContent

data class LinkContent(val title: String, val site: String, val address: String) : MessageContent

/** The message that a reply answers. A null author is the reader. */
data class Quote(val author: String?, val text: String, val id: String = "")

data class ReplyContent(val quote: Quote, val text: String) : MessageContent

/**
 * What a sender sees of an own message: a clock, one tick once sent, two grey ticks once on
 * every other phone, two teal ticks once everyone has seen it, or a mark when it failed.
 */
enum class Delivery { Sending, Sent, Delivered, Read, Failed }

data class ChatMessage(
    val id: String,
    val sender: Sender?,
    val time: String,
    val content: MessageContent,
    val delivery: Delivery = Delivery.Sent,
    val reactions: List<ReactionCount> = emptyList(),
    val sentAt: Long = 0
)

/** The text of a message that Copy and Reply take from it. */
fun MessageContent.copyText(): String = when (this) {
    is TextContent -> text
    is ReplyContent -> text
    is PhotoContent -> caption.orEmpty()
    is FileContent -> name
    is PollContent -> question
    is LinkContent -> address
    is VoiceContent, is VideoContent, is UnknownContent -> ""
}

/** The choices of the disappearing messages picker, in the order they are listed. */
enum class DisappearAfter(@StringRes val label: Int, val millis: Long) {
    Off(R.string.conversation_after_off, 0),
    Hour(R.string.conversation_after_hour, HOUR_MILLIS),
    Day(R.string.conversation_after_day, DAY_MILLIS),
    Week(R.string.conversation_after_week, WEEK_MILLIS),
    Month(R.string.conversation_after_month, MONTH_MILLIS),
    Quarter(R.string.conversation_after_quarter, QUARTER_MILLIS),
    Other(R.string.conversation_after_other, 0);

    /** Off and Other name no time, so the chat shows no line about it. */
    val hasTime: Boolean get() = this != Off && this != Other

    companion object {
        /** The choice for a stored time. A time that is none of the listed ones is Other. */
        fun fromMillis(millis: Long): DisappearAfter =
            entries.firstOrNull { it.millis == millis } ?: Other
    }
}

private const val HOUR_MILLIS = 3_600_000L
private const val DAY_MILLIS = 24 * HOUR_MILLIS
private const val WEEK_MILLIS = 7 * DAY_MILLIS
private const val MONTH_MILLIS = 30 * DAY_MILLIS
private const val QUARTER_MILLIS = 90 * DAY_MILLIS
