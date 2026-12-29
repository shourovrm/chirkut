package app.chirkut.ui.announcements

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.chirkut.R
import app.chirkut.community.ServerException
import app.chirkut.messaging.ChatService
import app.chirkut.messaging.NoticeAttachmentBody
import app.chirkut.messaging.NoticeEventBody
import app.chirkut.messaging.NoticePollBody
import app.chirkut.messaging.NoticeToPost
import app.chirkut.messaging.postNotice
import app.chirkut.messaging.sendVote
import java.io.File
import java.io.IOException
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
    /** True while a notice is on its way, which takes a moment when it has photos. */
    var posting by mutableStateOf(false)
        private set

    /** Posts the notice, then calls onPosted. A failure shows a message and stays. */
    fun post(notice: Notice, photos: List<File>, onPosted: () -> Unit) {
        if (service == null) {
            NoticeBoard.post(notice)
            onPosted()
            return
        }
        val extra = notice.attachment?.let { attachmentBody(it) }
        val toPost = NoticeToPost(notice.title, notice.body, extra, photos)
        scope.launch {
            posting = true
            val posted = attempt { service.postNotice(toPost) }
            posting = false
            if (posted) onPosted()
        }
    }

    /** The reader changed a notice: a vote is sent; Going is kept on this phone only. */
    fun change(entry: NoticeEntry, changed: Notice) {
        if (service == null) {
            NoticeBoard.replace(entry.id.toInt(), changed)
            return
        }
        when (val attachment = changed.attachment) {
            is NoticePoll -> attachment.votedIndex?.let { vote(service, entry, it) }
            is NoticeEvent -> scope.launch { service.setGoing(entry.id, attachment.isGoing) }
            null -> Unit
        }
    }

    private fun vote(service: ChatService, entry: NoticeEntry, option: Int) {
        scope.launch { attempt { service.sendVote(entry.chatId, entry.id, option) } }
    }

    // True when it worked. A person can retry each failure.
    private suspend fun attempt(work: suspend () -> Unit): Boolean = try {
        work()
        true
    } catch (e: ServerException) {
        failed(e)
    } catch (e: IllegalStateException) {
        failed(e)
    } catch (e: IOException) {
        failed(e)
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
