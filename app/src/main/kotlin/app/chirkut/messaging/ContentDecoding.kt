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
    val kind = json.getString("kind")
    val decoder = decoders[kind] ?: return UnknownBody(id, at, kind)
    return decoder(json, id, at)
}

private typealias Decoder = (JSONObject, String, Long) -> Content

// One small function per kind, found by the kind's name.
private val decoders: Map<String, Decoder> = mapOf(
    KIND_TEXT to ::decodeText,
    KIND_PHOTO to ::decodePhoto,
    KIND_FILE to ::decodeFile,
    KIND_VOICE to ::decodeVoice,
    KIND_POLL to ::decodePoll,
    KIND_VOTE to ::decodeVote,
    KIND_READ to ::decodeRead,
    KIND_NOTICE to ::decodeNotice,
    KIND_CALL to ::decodeCall,
    KIND_CHAT to ::decodeChatInfo
)

private fun decodeText(json: JSONObject, id: String, at: Long): Content =
    TextBody(id, at, json.getString("text"), json.optionalString("replyTo"))

private fun decodePhoto(json: JSONObject, id: String, at: Long): Content =
    PhotoBody(id, at, json.file(), json.optionalString("caption"))

private fun decodeFile(json: JSONObject, id: String, at: Long): Content =
    FileBody(id, at, json.file())

private fun decodeVoice(json: JSONObject, id: String, at: Long): Content =
    VoiceBody(id, at, json.file(), json.getInt("seconds"), json.bars())

private fun decodePoll(json: JSONObject, id: String, at: Long): Content =
    PollBody(id, at, json.getString("question"), json.getJSONArray("options").texts())

private fun decodeVote(json: JSONObject, id: String, at: Long): Content =
    VoteBody(id, at, json.getString("poll"), json.getInt("option"))

private fun decodeRead(json: JSONObject, id: String, at: Long): Content =
    ReadBody(id, at, json.getString("upTo"))

private fun decodeCall(json: JSONObject, id: String, at: Long): Content =
    CallBody(id, at, json.getString("call"), json.getString("step"), json.getString("data"))

private fun decodeChatInfo(json: JSONObject, id: String, at: Long): Content =
    ChatInfoBody(id, at, json.getString("title"), json.getString("type"))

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

private fun decodeNotice(json: JSONObject, id: String, at: Long): Content = json.notice(id, at)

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
