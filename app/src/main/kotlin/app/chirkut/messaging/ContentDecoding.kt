package app.chirkut.messaging

import app.chirkut.community.CommunityAddress
import app.chirkut.community.objects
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
    KIND_VIDEO to ::decodeVideo,
    KIND_POLL to ::decodePoll,
    KIND_VOTE to ::decodeVote,
    KIND_READ to ::decodeRead,
    KIND_RECEIVED to ::decodeReceived,
    KIND_DELETE to ::decodeDelete,
    KIND_NOTICE to ::decodeNotice,
    KIND_CALL to ::decodeCall,
    KIND_CHAT to ::decodeChatInfo,
    KIND_REACTION to ::decodeReaction,
    KIND_SKIN to ::decodeSkin,
    KIND_CONTACT to ::decodeContact,
    KIND_LEAVE to { json, id, at -> LeaveBody(id, at, json.getString("remover")) }
)

internal fun decodeCall(json: JSONObject, id: String, at: Long): Content =
    CallBody(id, at, json.getString("call"), json.getString("step"), json.getString("data"))

internal fun JSONObject.optionalString(name: String): String? =
    if (has(name)) getString(name) else null

internal fun JSONArray.texts(): List<String> = List(length()) { getString(it) }

internal fun JSONObject.bars(): List<Float> {
    val array = getJSONArray("bars")
    return List(array.length()) { array.getDouble(it).toFloat() }
}

internal fun JSONObject.file() = SealedFile(
    fileId = getString("fileId"),
    fileKey = getString("fileKey"),
    name = getString("name"),
    size = getLong("size"),
    mime = getString("mime"),
    home = home()
)

private fun JSONObject.home(): CommunityAddress? {
    if (!has("server")) return null
    return try {
        CommunityAddress(getString("server"), getString("community"))
    } catch (bad: IllegalArgumentException) {
        throw JSONException("the file has no valid address").apply { initCause(bad) }
    }
}

internal fun decodeNotice(json: JSONObject, id: String, at: Long): Content = json.notice(id, at)

internal fun JSONObject.notice(id: String, at: Long): NoticeBody {
    val attachment = when {
        has("event") -> getJSONObject("event").let {
            NoticeEventBody(it.getString("when"), it.getString("place"))
        }
        has("poll") -> getJSONObject("poll").let {
            NoticePollBody(it.getString("question"), it.getJSONArray("options").texts())
        }
        else -> null
    }
    // A notice from an app without photos in notices has none.
    val photos = optJSONArray("photos")?.objects().orEmpty().map { it.file() }
    return NoticeBody(id, at, getString("title"), getString("details"), attachment, photos)
}
