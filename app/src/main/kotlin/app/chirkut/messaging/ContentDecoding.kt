package app.chirkut.messaging

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Reads the JSON of a content. A kind this version does not know becomes an UnknownBody.
 * Throws JSONException when the JSON is broken or a field of a known kind is missing.
 */
@Throws(JSONException::class)
fun decodeContent(bytes: ByteArray): Content {
    val json = JSONObject(bytes.decodeToString())
    val id = json.getString("id")
    val at = json.getLong("at")
    return when (val kind = json.getString("kind")) {
        KIND_TEXT -> TextBody(id, at, json.getString("text"), json.optionalString("replyTo"))
        KIND_PHOTO -> PhotoBody(id, at, json.file(), json.optionalString("caption"))
        KIND_FILE -> FileBody(id, at, json.file())
        KIND_VOICE -> VoiceBody(id, at, json.file(), json.getInt("seconds"), json.bars())
        KIND_POLL -> json.poll(id, at)
        KIND_VOTE -> VoteBody(id, at, json.getString("poll"), json.getInt("option"))
        KIND_READ -> ReadBody(id, at, json.getString("upTo"))
        KIND_NOTICE -> json.notice(id, at)
        KIND_CALL -> json.call(id, at)
        KIND_CHAT -> ChatInfoBody(id, at, json.getString("title"), json.getString("type"))
        else -> UnknownBody(id, at, kind)
    }
}

private fun JSONObject.optionalString(name: String): String? =
    if (has(name)) getString(name) else null

private fun JSONArray.texts(): List<String> = List(length()) { getString(it) }

private fun JSONObject.bars(): List<Float> {
    val array = getJSONArray("bars")
    return List(array.length()) { array.getDouble(it).toFloat() }
}

private fun JSONObject.file() = SealedFile(
    fileId = getString("fileId"),
    fileKey = getString("fileKey"),
    name = getString("name"),
    size = getLong("size"),
    mime = getString("mime")
)

private fun JSONObject.poll(id: String, at: Long) =
    PollBody(id, at, getString("question"), getJSONArray("options").texts())

private fun JSONObject.call(id: String, at: Long) =
    CallBody(id, at, getString("call"), getString("step"), getString("data"))

private fun JSONObject.notice(id: String, at: Long): NoticeBody {
    val attachment = when {
        has("event") -> getJSONObject("event").let {
            NoticeEventBody(it.getString("when"), it.getString("place"))
        }
        has("poll") -> getJSONObject("poll").let {
            NoticePollBody(it.getString("question"), it.getJSONArray("options").texts())
        }
        else -> null
    }
    return NoticeBody(id, at, getString("title"), getString("details"), attachment)
}
