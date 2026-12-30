package app.chirkut.ui.chats

import android.content.Context
import android.util.Log
import androidx.annotation.DrawableRes
import app.chirkut.R
import app.chirkut.messaging.Content
import app.chirkut.messaging.PhotoBody
import app.chirkut.messaging.VideoBody
import app.chirkut.messaging.VoiceBody
import app.chirkut.messaging.decodeContent
import app.chirkut.sample.CallDirection
import app.chirkut.sample.ChatSummary
import app.chirkut.storage.CallHistoryEntry
import app.chirkut.storage.ChatKind
import app.chirkut.storage.ChatListRow
import app.chirkut.ui.calls.direction
import app.chirkut.ui.calls.kindLabel
import app.chirkut.ui.calls.resultText
import app.chirkut.ui.conversation.Outgoing
import app.chirkut.ui.conversation.colorIndexOf
import app.chirkut.ui.conversation.plainText
import org.json.JSONException

/** The row of a real chat as the list draws it. */
fun ChatListRow.toSummary(context: Context): ChatSummary {
    val content = lastContent()
    val name = if (kind ==
        ChatKind.Self
    ) {
        context.getString(R.string.chats_notes_to_yourself)
    } else {
        title
    }
    return ChatSummary(
        name = name,
        initials = name.take(1).uppercase(),
        colorIndex = colorIndexOf(facts.personKey ?: id),
        lastLine = content?.plainText(context).orEmpty(),
        time = last.lastAt?.let { formatChatTime(context, it) }.orEmpty(),
        lineIcon = content?.let { iconOf(it) },
        unread = facts.unread
    )
}

/**
 * The row of a chat with [calls], those with its person, newest first. A call that came after
 * the last message is what the row tells about.
 */
fun ChatListRow.toItem(context: Context, calls: List<CallHistoryEntry>): ChatListItem {
    val lastMessageAt = last.lastAt ?: 0
    val call = calls.firstOrNull()?.takeIf { it.timing.startedAtMillis > lastMessageAt }
    if (call == null) return ChatListItem(id, toSummary(context), lastMessageAt, this)
    val notSeen = calls.takeWhile { it.timing.missed && !it.seen }.size
    val missed = notSeen.coerceAtLeast(1)
    val summary = toSummary(context).copy(
        lastLine = if (call.timing.missed) {
            context.resources.getQuantityString(R.plurals.calls_missed, missed, missed)
        } else {
            call.resultText(context, call.kindLabel())
        },
        time = formatChatTime(context, call.timing.startedAtMillis),
        lineIcon = iconOf(call),
        unread = facts.unread + notSeen
    )
    return ChatListItem(id, summary, call.timing.startedAtMillis, this)
}

@DrawableRes
private fun iconOf(call: CallHistoryEntry): Int = when (call.direction()) {
    CallDirection.Missed -> R.drawable.ic_call_missed
    CallDirection.Incoming -> R.drawable.ic_call_received
    CallDirection.Outgoing -> R.drawable.ic_call_made
}

@DrawableRes
private fun iconOf(content: Content): Int? = when (content) {
    is PhotoBody -> R.drawable.ic_image
    is VoiceBody -> R.drawable.ic_mic
    is VideoBody -> R.drawable.ic_videocam
    else -> null
}

// A last message that no longer reads shows an empty line.
private fun ChatListRow.lastContent(): Content? {
    val json = last.lastContent ?: return null
    return try {
        decodeContent(json.encodeToByteArray())
    } catch (e: JSONException) {
        Log.w("ChatRows", "the last message of $id is not readable", e)
        null
    }
}
