package app.chirkut.ui.conversation

import android.content.Context
import app.chirkut.R
import app.chirkut.media.formatDuration
import app.chirkut.messaging.Content
import app.chirkut.messaging.FileBody
import app.chirkut.messaging.NoticeBody
import app.chirkut.messaging.PhotoBody
import app.chirkut.messaging.PollBody
import app.chirkut.messaging.TextBody
import app.chirkut.messaging.UnknownBody
import app.chirkut.messaging.VideoBody
import app.chirkut.messaging.VoiceBody

/** One plain line for a content, for a quote or the last line of a chat. */
fun Content.plainText(context: Context): String = when (this) {
    is PhotoBody -> caption ?: context.getString(R.string.media_photo)
    is VideoBody -> context.getString(R.string.media_video)
    is UnknownBody -> context.getString(R.string.media_unknown_message)
    else -> shortText()
}

private fun Content.shortText(): String = when (this) {
    is TextBody -> text
    is FileBody -> file.name
    is VoiceBody -> formatDuration(seconds)
    is PollBody -> question
    is NoticeBody -> title
    else -> ""
}

/** An index for the avatar colours that stays the same for the same member key or chat id. */
fun colorIndexOf(key: String): Int = key.hashCode() and Int.MAX_VALUE
