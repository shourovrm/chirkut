package app.chirkut.ui.conversation

import android.content.Context
import app.chirkut.messaging.forward
import app.chirkut.ui.share.SharedItem

/**
 * Puts what another app shared into this chat: a text is sent, a photo waits in the composer
 * for a caption, a video is made ready and sent, anything else is sent as a file (a photo or
 * video of an unusual type waits for the person's answer first). Forwarded
 * messages are sent as copies.
 */
suspend fun ConversationState.receiveShared(context: Context, item: SharedItem) {
    when (item) {
        is SharedItem.Text -> send(item.text)
        is SharedItem.Media -> when {
            item.type.startsWith("image/") -> addPhoto(context, item.uri)
            item.type.startsWith("video/") -> addVideo(context, item.uri)
            else -> addFile(context, item.uri)
        }
        is SharedItem.Forward -> link?.let { live ->
            guarded { live.service.forward(item.messageIds, live.chatId) }
        }
    }
}
