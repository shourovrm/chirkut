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
        is TextBody -> json.put("text", content.text).putIfPresent("replyTo", content.replyTo)
        is PhotoBody -> json.putFile(content.file).putIfPresent("caption", content.caption)
        is FileBody -> json.putFile(content.file)
        is VoiceBody -> json.putFile(content.file).putVoice(content)
        is PollBody -> json.put("question", content.question)
            .put("options", content.options.array())
        is VoteBody -> json.put("poll", content.poll).put("option", content.option)
        is ReadBody -> json.put("upTo", content.upTo)
        is NoticeBody -> json.putNotice(content)
        is CallBody -> json.put("call", content.call).put("step", content.step)
            .put("data", content.data)
        is ChatInfoBody -> json.put("title", content.title).put("type", content.type)
        is UnknownBody -> Unit
    }
    return json.toString().encodeToByteArray()
}

private fun JSONObject.putIfPresent(name: String, value: String?): JSONObject =
    if (value == null) this else put(name, value)

private fun List<String>.array(): JSONArray = JSONArray(this)

private fun JSONObject.putFile(file: SealedFile): JSONObject = put("fileId", file.fileId)
    .put("fileKey", file.fileKey)
    .put("name", file.name)
    .put("size", file.size)
    .put("mime", file.mime)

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
    return this
}
