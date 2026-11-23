package app.chirkut.messaging

import org.json.JSONObject

// The decoders of the kinds a person writes: text, photo, file, voice note, video and poll.

internal fun decodeText(json: JSONObject, id: String, at: Long): Content =
    TextBody(id, at, json.getString("text"), json.optionalString("replyTo"), json.linkCard())

// A message from an app without link cards has none.
private fun JSONObject.linkCard(): LinkCard? {
    val card = optJSONObject("link") ?: return null
    return LinkCard(
        card.getString("url"),
        card.getString("title"),
        card.getString("site"),
        card.optionalString("picture")
    )
}

internal fun decodePhoto(json: JSONObject, id: String, at: Long): Content =
    PhotoBody(id, at, json.file(), json.optionalString("caption"))

internal fun decodeFile(json: JSONObject, id: String, at: Long): Content =
    FileBody(id, at, json.file())

internal fun decodeVoice(json: JSONObject, id: String, at: Long): Content =
    VoiceBody(id, at, json.file(), json.getInt("seconds"), json.bars())

internal fun decodeVideo(json: JSONObject, id: String, at: Long): Content =
    VideoBody(id, at, json.file(), json.getInt("seconds"))

internal fun decodePoll(json: JSONObject, id: String, at: Long): Content =
    PollBody(id, at, json.getString("question"), json.getJSONArray("options").texts())
