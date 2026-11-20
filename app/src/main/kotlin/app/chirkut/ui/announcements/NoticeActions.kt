package app.chirkut.ui.announcements

import android.content.Context
import android.util.Log
import android.widget.Toast
import app.chirkut.R
import app.chirkut.community.ServerException
import app.chirkut.messaging.ChatService
import app.chirkut.messaging.NoticeAttachmentBody
import app.chirkut.messaging.NoticeEventBody
import app.chirkut.messaging.NoticePollBody
import app.chirkut.messaging.postNotice
import app.chirkut.messaging.sendVote
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val TAG = "NoticeActions"

/**
 * What the reader does on the announcements screens. With a ChatService a notice is posted
 * to the community and a vote is sent; without one the sample board in NoticeBoard changes.
 */
class NoticeActions(
    private val service: ChatService?,
    private val scope: CoroutineScope,
    private val context: Context
) {
    /** Posts the notice, then calls onPosted. A failure shows a message and stays. */
    fun post(notice: Notice, onPosted: () -> Unit) {
        if (service == null) {
            NoticeBoard.post(notice)
            onPosted()
            return
        }
        val extra = notice.attachment?.let { attachmentBody(it) }
        scope.launch {
            if (attempt { service.postNotice(notice.title, notice.body, extra) }) onPosted()
        }
    }

    /** The reader changed a notice: a vote is sent; a Going toggle is only kept for samples. */
    fun change(entry: NoticeEntry, changed: Notice) {
        if (service == null) {
            NoticeBoard.replace(entry.id.toInt(), changed)
            return
        }
        val votedIndex = (changed.attachment as? NoticePoll)?.votedIndex ?: return
        scope.launch { attempt { service.sendVote(entry.chatId, entry.id, votedIndex) } }
    }

    // True when it worked. A person can retry both failures.
    private suspend fun attempt(work: suspend () -> Unit): Boolean {
        return try {
            work()
            true
        } catch (e: ServerException) {
            failed(e)
        } catch (e: IllegalStateException) {
            failed(e)
        }
    }

    private fun failed(cause: Exception): Boolean {
        Log.w(TAG, "an announcements action failed", cause)
        Toast.makeText(context, R.string.notice_failed, Toast.LENGTH_SHORT).show()
        return false
    }
}

private fun attachmentBody(attachment: NoticeAttachment): NoticeAttachmentBody = when (attachment) {
    is NoticeEvent -> NoticeEventBody(attachment.whenText, attachment.place)
    is NoticePoll -> NoticePollBody(attachment.question, attachment.options.map { it.text })
}
