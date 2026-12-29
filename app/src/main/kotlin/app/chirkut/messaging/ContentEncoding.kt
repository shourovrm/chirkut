package app.chirkut.messaging

import org.json.JSONArray
import org.json.JSONObject

/** The bytes of a content: its JSON, as docs/messaging.md describes. */
fun encodeContent(content: Content): ByteArray {
    val json = JSONObject()
        .put("id", content.id)
        .put("at", content.at)
        .put("kind", content.kind)
    when (content) {
        is TextBody, is PhotoBody, is FileBody, is VoiceBody, is VideoBody, is PollBody ->
            json.putMessage(content)
        is VoteBody, is ReadBody, is ReceivedBody, is DeleteBody, is NoticeBody ->
            json.putChange(content)
        is ReactionBody -> json.put("target", content.target).put("emoji", content.emoji)
        is SkinBody -> json.put("skin", content.skin)
        is CallBody, is ChatInfoBody, is ContactBody -> json.putSignal(content)
        is LeaveBody -> json.put("remover", content.remover)
        is UnknownBody -> Unit
    }
    return json.toString().encodeToByteArray()
}

// The contents that are shown as messages.
private fun JSONObject.putMessage(content: Content): JSONObject = when (content) {
    is TextBody -> put("text", content.text)
        .putIfPresent("replyTo", content.replyTo)
        .putLink(content.link)
    is PhotoBody -> putFile(content.file).putIfPresent("caption", content.caption)
    is FileBody -> putFile(content.file)
    is VoiceBody -> putFile(content.file).putVoice(content)
    is VideoBody -> putFile(content.file).put("seconds", content.seconds)
    is PollBody -> put("question", content.question).put("options", content.options.array())
    else -> this
}

// The contents that change something that is already there, and notices.
private fun JSONObject.putChange(content: Content): JSONObject = when (content) {
    is VoteBody -> put("poll", content.poll).put("option", content.option)
    is ReadBody -> put("upTo", content.upTo)
    is ReceivedBody -> put("upTo", content.upTo)
    is DeleteBody -> put("targets", content.targets.array())
    is NoticeBody -> putNotice(content)
    else -> this
}

// The contents that are handled and not shown.
private fun JSONObject.putSignal(content: Content): JSONObject = when (content) {
    is CallBody -> put("call", content.call).put("step", content.step).put("data", content.data)
    is ChatInfoBody -> put("title", content.title).put("type", content.type)
    is ContactBody -> put("code", content.code)
    else -> this
}

private fun JSONObject.putIfPresent(name: String, value: String?): JSONObject =
    if (value == null) this else put(name, value)

private fun List<String>.array(): JSONArray = JSONArray(this)

internal fun JSONObject.putFile(file: SealedFile): JSONObject = put("fileId", file.fileId)
    .put("fileKey", file.fileKey)
    .put("name", file.name)
    .put("size", file.size)
    .put("mime", file.mime)
    .putIfPresent("server", file.home?.origin)
    .putIfPresent("community", file.home?.community)

private fun JSONObject.putVoice(voice: VoiceBody): JSONObject =
    put("seconds", voice.seconds).put("bars", JSONArray(voice.bars.map { it.toDouble() }))

private fun JSONObject.putNotice(notice: NoticeBody): JSONObject {
    put("title", notice.title).put("details", notice.details)
    when (val attachment = notice.attachment) {
        is NoticeEventBody -> put(
            "event",
            JSONObject().put("when", attachment.whenText).put("place", attachment.place)
        )
        is NoticePollBody -> put(
            "poll",
            JSONObject().put("question", attachment.question)
                .put("options", attachment.options.array())
        )
        null -> Unit
    }
    if (notice.photos.isNotEmpty()) {
        put("photos", JSONArray(notice.photos.map { JSONObject().putFile(it) }))
    }
    return this
}

private fun JSONObject.putLink(link: LinkCard?): JSONObject {
    if (link == null) return this
    val card = JSONObject()
        .put("url", link.url)
        .put("title", link.title)
        .put("site", link.site)
        .putIfPresent("picture", link.picture)
    return put("link", card)
}
