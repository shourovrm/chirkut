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
import app.chirkut.sample.ChatSummary
import app.chirkut.storage.ChatKind
import app.chirkut.storage.ChatListRow
import app.chirkut.ui.conversation.colorIndexOf
import app.chirkut.ui.conversation.plainText
import org.json.JSONException

/** The row of a real chat as the list draws it. */
fun ChatListRow.toSummary(context: Context): ChatSummary {
    val content = lastContent()
    val name = if (kind == ChatKind.Self) context.getString(R.string.chat_self) else title
    return ChatSummary(
        name = name,
        initials = name.take(1).uppercase(),
        colorIndex = colorIndexOf(id),
        lastLine = content?.plainText(context).orEmpty(),
        time = last.lastAt?.let { formatChatTime(context, it) }.orEmpty(),
        lineIcon = content?.let { iconOf(it) },
        unread = facts.unread
    )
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
