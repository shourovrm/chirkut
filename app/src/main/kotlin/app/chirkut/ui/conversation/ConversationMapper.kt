package app.chirkut.ui.conversation

import android.content.Context
import android.util.Log
import app.chirkut.media.formatDuration
import app.chirkut.messaging.ChatService
import app.chirkut.messaging.Content
import app.chirkut.messaging.Conversation
import app.chirkut.messaging.FileBody
import app.chirkut.messaging.NoticeBody
import app.chirkut.messaging.PhotoBody
import app.chirkut.messaging.PollBody
import app.chirkut.messaging.TextBody
import app.chirkut.messaging.VideoBody
import app.chirkut.messaging.VoiceBody
import app.chirkut.messaging.decodeContent
import app.chirkut.messaging.nameOf
import app.chirkut.storage.MessageState
import app.chirkut.storage.StoredMessage
import app.chirkut.ui.chats.formatClock
import org.json.JSONException

private const val SHORT_KEY = 6

class ShownMessage(val stored: StoredMessage, val content: Content)

/** Turns the stored messages of a real chat into the messages the screen draws. */
class ConversationMapper(
    private val context: Context,
    private val ownKey: String,
    private val names: Map<String, String>,
    private val conversation: Conversation,
    private val shown: List<ShownMessage>
) {
    // Grouped once, so a message does not look through every reaction of the chat.
    private val reactionsByMessage = conversation.reactions.groupBy { it.messageId }

    fun messages(): List<ChatMessage> = shown.map { item ->
        ChatMessage(
            id = item.stored.id,
            sender = sender(item.stored.senderKey),
            time = formatClock(item.content.at),
            content = content(item),
            delivery = delivery(item.stored.state),
            reactions = reactionCounts(reactionsByMessage[item.stored.id].orEmpty(), ownKey),
            sentAt = item.stored.body.sentAt
        )
    }

    private fun sender(key: String): Sender? {
        if (key == ownKey) return null
        return Sender(names[key] ?: key.take(SHORT_KEY), colorIndexOf(key))
    }

    private fun delivery(state: MessageState): Delivery = when (state) {
        MessageState.Sending -> Delivery.Sending
        MessageState.Sent -> Delivery.Sent
        MessageState.Delivered -> Delivery.Delivered
        MessageState.Read -> Delivery.Read
        MessageState.Failed -> Delivery.Failed
    }

    private fun content(item: ShownMessage): MessageContent = when (val body = item.content) {
        is TextBody -> text(body)
        is PollBody -> poll(body)
        is NoticeBody -> TextContent(body.title)
        else -> media(body) ?: UnknownContent(body.kind)
    }

    // The contents that carry a file; null for any other kind.
    private fun media(body: Content): MessageContent? = when (body) {
        is PhotoBody -> PhotoContent(body.caption, remote = body.file)
        is FileBody -> FileContent(
            name = body.file.name,
            details = fileDetails(context, body.file.name, body.file.size),
            remote = body.file
        )
        is VoiceBody -> VoiceContent(formatDuration(body.seconds), body.bars, remote = body.file)
        is VideoBody -> VideoContent(formatDuration(body.seconds), remote = body.file)
        else -> null
    }

    // A reply whose original is gone is shown as plain text.
    private fun text(body: TextBody): MessageContent {
        val original = shown.firstOrNull { it.stored.id == body.replyTo }
            ?: return TextContent(body.text, body.link)
        val author = sender(original.stored.senderKey)?.name
        val quote = Quote(author, original.content.plainText(context), original.stored.id)
        return ReplyContent(quote, body.text)
    }

    private fun poll(body: PollBody): PollContent {
        val cast = conversation.votes.filter { it.pollId == body.id }
        val options = body.options.mapIndexed { index, text ->
            PollOption(
                text = text,
                votes = cast.count { it.option == index },
                ownVote = cast.any { it.voterKey == ownKey && it.option == index }
            )
        }
        return PollContent(body.question, options)
    }
}

/** The shown messages of the conversation, with the names of their senders looked up. */
suspend fun Conversation.toChatMessages(service: ChatService, context: Context): List<ChatMessage> {
    val items = messages.mapNotNull { stored -> shown(stored) }
    val keys = items.map { it.stored.senderKey }.distinct()
    val names = keys.mapNotNull { key -> service.nameOf(key)?.let { key to it } }.toMap()
    return ConversationMapper(context, service.ownKey, names, this, items).messages()
}

// A stored message that no longer reads is left out; the broken JSON is not shown as text.
private fun shown(stored: StoredMessage): ShownMessage? = try {
    ShownMessage(stored, decodeContent(stored.body.contentJson.encodeToByteArray()))
} catch (e: JSONException) {
    Log.w("ConversationMapper", "message " + stored.id + " is not readable", e)
    null
}
