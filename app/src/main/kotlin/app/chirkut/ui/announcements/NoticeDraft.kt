package app.chirkut.ui.announcements

import java.io.File
import java.io.Serializable

enum class NoticeEditor { Poll, Event }

data class PollDraft(
    val question: String = "",
    val options: List<String> = List(MIN_OPTIONS) { "" }
) : Serializable {
    fun withOption(index: Int, text: String): PollDraft =
        copy(options = options.mapIndexed { i, old -> if (i == index) text else old })

    fun withoutOption(index: Int): PollDraft = copy(
        options = options.filterIndexed { i, _ ->
            i != index
        }
    )

    fun withNewOption(): PollDraft = copy(options = options + "")

    fun toPoll(): NoticePoll? {
        val filled = options.filter { it.isNotBlank() }.map { PollOption(it.trim(), votes = 0) }
        if (question.isBlank() || filled.size < MIN_OPTIONS) return null
        return NoticePoll(question.trim(), filled)
    }

    companion object {
        private const val serialVersionUID = 1L
        const val MIN_OPTIONS = 2
        const val MAX_OPTIONS = 6
    }
}

data class EventDraft(val date: String = "", val time: String = "", val place: String = "") :
    Serializable {
    fun toEvent(): NoticeEvent? {
        if (date.isBlank()) return null
        val whenText = listOf(date, time).filter { it.isNotBlank() }.joinToString(", ")
        return NoticeEvent(whenText, place.trim(), going = 0)
    }

    companion object {
        private const val serialVersionUID = 1L
    }
}

/** What the reader has typed on the New notice screen. */
data class NoticeDraft(
    val title: String = "",
    val details: String = "",
    val editor: NoticeEditor? = null,
    val poll: PollDraft = PollDraft(),
    val event: EventDraft = EventDraft(),
    val photos: List<File> = emptyList()
) : Serializable {
    val canPost: Boolean get() = title.isNotBlank()

    /** Adds the picked photos, up to what one notice holds. */
    fun withPhotos(picked: List<File>): NoticeDraft =
        copy(photos = (photos + picked).take(MAX_PHOTOS))

    /** Opens the editor of the tapped chip, or closes it when it is already open. */
    fun toggleEditor(chosen: NoticeEditor): NoticeDraft =
        copy(editor = if (editor == chosen) null else chosen)

    fun toNotice(author: String, time: String): Notice {
        val attachment = when (editor) {
            NoticeEditor.Poll -> poll.toPoll()
            NoticeEditor.Event -> event.toEvent()
            null -> null
        }
        return Notice(author, time, title.trim(), details.trim(), attachment)
    }

    companion object {
        private const val serialVersionUID = 1L
        const val MAX_PHOTOS = 4
    }
}
