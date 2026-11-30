package app.chirkut.ui.conversation

import android.util.Log
import app.chirkut.R
import app.chirkut.community.ServerException
import app.chirkut.media.FileTooLargeException
import app.chirkut.media.RecordedVoice
import app.chirkut.media.formatDuration
import app.chirkut.messaging.react
import app.chirkut.messaging.sendVote
import java.io.File
import java.io.IOException
import kotlinx.coroutines.launch

private const val TAG = "ConversationOutbox"

/** What the person sends from the composer, before it is a message. */
sealed interface Outgoing

class OutText(val text: String, val replyTo: Quote?) : Outgoing

class OutPhoto(val file: File, val caption: String?) : Outgoing

class OutFile(val file: File, val details: String) : Outgoing

class OutVoice(val voice: RecordedVoice) : Outgoing

class OutVideo(val file: File, val seconds: Int) : Outgoing

class OutPoll(val poll: PollContent) : Outgoing

/**
 * Sends it through the ChatService when the chat is real. A sample chat has no one to send
 * to, so the message is only added to the list.
 */
fun ConversationState.deliver(outgoing: Outgoing) {
    val live = link
    if (live == null) {
        append(localContent(outgoing))
        return
    }
    guarded { live.send(outgoing) }
}

/** Casts the reader's vote in a poll of a real chat. */
fun ConversationState.vote(pollId: String, option: Int) {
    val live = link ?: return
    guarded { live.service.sendVote(live.chatId, pollId, option) }
}

/** True when the message can be reacted to: in a real chat, sent, and of a known kind. */
fun ConversationState.canReactTo(message: ChatMessage): Boolean {
    val settled = message.delivery != Delivery.Sending && message.delivery != Delivery.Failed
    return link != null && settled && message.content !is UnknownContent
}

/** Gives the reaction to the message, or removes it when the reader already gave that one. */
fun ConversationState.react(message: ChatMessage, emoji: String) {
    val live = link
    if (live == null || !canReactTo(message)) return
    val given = message.reactions.any { it.emoji == emoji && it.own }
    guarded { live.service.react(live.chatId, message.id, if (given) "" else emoji) }
    clearSelection()
}

/** Runs the work and turns the failures a person can act on into a notice. */
internal fun ConversationState.guarded(work: suspend () -> Unit) {
    scope.launch {
        try {
            work()
        } catch (e: ServerException) {
            fail(e, R.string.media_send_failed)
        } catch (e: IllegalStateException) {
            fail(e, R.string.media_send_failed)
        } catch (e: FileTooLargeException) {
            fail(e, R.string.media_too_large)
        } catch (e: IOException) {
            fail(e, R.string.media_add_failed)
        }
    }
}

private fun ConversationState.fail(cause: Exception, notice: Int) {
    Log.w(TAG, "an action failed", cause)
    this.notice = notice
}

private fun localContent(outgoing: Outgoing): MessageContent = when (outgoing) {
    is OutText -> outgoing.replyTo?.let { ReplyContent(it, outgoing.text) }
        ?: TextContent(outgoing.text)
    is OutPhoto -> PhotoContent(outgoing.caption, outgoing.file)
    is OutFile -> FileContent(outgoing.file.name, outgoing.details, outgoing.file)
    is OutVoice -> VoiceContent(
        formatDuration(outgoing.voice.seconds),
        outgoing.voice.bars,
        outgoing.voice.file
    )
    is OutVideo -> VideoContent(formatDuration(outgoing.seconds), outgoing.file)
    is OutPoll -> outgoing.poll
}
