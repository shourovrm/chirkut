package app.chirkut.ui.announcements

import android.content.Context
import android.util.Log
import app.chirkut.messaging.ChatService
import app.chirkut.messaging.Conversation
import app.chirkut.messaging.NoticeAttachmentBody
import app.chirkut.messaging.NoticeBody
import app.chirkut.messaging.NoticeEventBody
import app.chirkut.messaging.NoticePollBody
import app.chirkut.messaging.decodeContent
import app.chirkut.messaging.nameOf
import app.chirkut.storage.StoredMessage
import app.chirkut.storage.StoredVote
import app.chirkut.ui.chats.formatNoticeTime
import app.chirkut.ui.conversation.colorIndexOf
import org.json.JSONException

private const val TAG = "NoticeSource"

/** A notice with the ids that votes need: the announcements chat and the notice's own id. */
class NoticeEntry(val chatId: String, val id: String, val notice: Notice)

/** Turns the stored notices of the announcements chat into the notices the screen draws. */
class NoticeSource(private val service: ChatService, private val context: Context) {
    /** Newest first. */
    suspend fun entries(
        chatId: String,
        conversation: Conversation,
        going: Set<String>
    ): List<NoticeEntry> {
        val entries = mutableListOf<NoticeEntry>()
        for (stored in conversation.messages) {
            val body = noticeOf(stored) ?: continue
            val notice = notice(stored, body, conversation.votes)
            val shown = if (body.id in going) notice.withGoing() else notice
            entries += NoticeEntry(chatId, body.id, shown)
        }
        return entries.asReversed()
    }

    private suspend fun notice(
        stored: StoredMessage,
        body: NoticeBody,
        votes: List<StoredVote>
    ): Notice {
        val name = service.nameOf(stored.senderKey) ?: stored.senderKey.take(SHORT_KEY)
        val author = NoticeAuthor(name, name.take(1).uppercase(), colorIndexOf(stored.senderKey))
        val attachment = attachment(body, votes.filter { it.pollId == body.id })
        val time = formatNoticeTime(context, body.at)
        return Notice(author, time, body.title, body.details, attachment)
    }

    private fun attachment(body: NoticeBody, cast: List<StoredVote>): NoticeAttachment? =
        when (val extra: NoticeAttachmentBody? = body.attachment) {
            is NoticeEventBody -> NoticeEvent(extra.whenText, extra.place, going = 0)
            is NoticePollBody -> NoticePoll(
                question = extra.question,
                options = extra.options.mapIndexed { index, text ->
                    PollOption(text, cast.count { it.option == index })
                },
                votedIndex = cast.firstOrNull { it.voterKey == service.ownKey }?.option
            )
            null -> null
        }
}

private const val SHORT_KEY = 6

// Only this member's own answer is known: it is kept on the phone and not sent.
private fun Notice.withGoing(): Notice {
    val event = attachment as? NoticeEvent ?: return this
    return copy(attachment = event.toggleGoing())
}

// A stored message that no longer reads is left out of the board.
private fun noticeOf(stored: StoredMessage): NoticeBody? = try {
    decodeContent(stored.body.contentJson.encodeToByteArray()) as? NoticeBody
} catch (e: JSONException) {
    Log.w(TAG, "notice " + stored.id + " is not readable", e)
    null
}
