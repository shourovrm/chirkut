package app.chirkut.call

import android.util.Log
import java.security.SecureRandom
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

private const val TAG = "CallContent"
private const val KIND_CALL = "call"
private const val ID_BYTES = 16

// The data of a hang-up that ends the call for everyone. A version that does not know it
// reads a plain hang-up.
private const val EVERYONE = "everyone"

// The data of a microphone step.
private const val MUTED = "muted"
private const val UNMUTED = "on"
private val random = SecureRandom()

/** One step of a call as it travels inside a chat: the content of kind call. */
class CallContent(val callId: String, val signal: SignalMessage, val sentAtMillis: Long)

/** A fresh id for a call, or for a content: 16 random bytes as hex. */
fun newCallId(): String {
    val bytes = ByteArray(ID_BYTES)
    random.nextBytes(bytes)
    return bytes.toHexString()
}

fun encodeCallContent(content: CallContent): ByteArray {
    val json = JSONObject()
        .put("id", newCallId())
        .put("at", content.sentAtMillis)
        .put("kind", KIND_CALL)
        .put("call", content.callId)
        .put("step", stepName(content.signal))
        .put("data", stepData(content.signal))
    val signal = content.signal
    if (signal is SignalMessage.Offer && signal.with.isNotEmpty()) {
        json.put("with", JSONArray(signal.with))
    }
    if (signal is SignalMessage.Offer) json.putOpt("starter", signal.starter)
    return json.toString().encodeToByteArray()
}

/** Reads a content of kind call. It throws when the bytes are not one. */
fun decodeCallContent(bytes: ByteArray): CallContent {
    val json = JSONObject(bytes.decodeToString())
    require(json.getString("kind") == KIND_CALL) { "this content is not of kind call" }
    val data = json.optString("data")
    val signal = when (val step = json.getString("step")) {
        "offer" -> offerOf(json, data)
        "ringing" -> SignalMessage.Ringing
        "answer" -> SignalMessage.Answer(data)
        "candidate" -> candidateOf(data)
        "hangup" ->
            if (data == EVERYONE) SignalMessage.EndForEveryone else SignalMessage.HangUp
        "decline" -> SignalMessage.Decline
        else -> stepAmongConnected(step, data)
    }
    return CallContent(json.getString("call"), signal, json.getLong("at"))
}

/**
 * Reads what another phone sent. What arrives from outside is not trusted: a content that
 * cannot be read is logged and left out, and never stops the app.
 */
fun readCallContent(bytes: ByteArray): CallContent? = try {
    decodeCallContent(bytes)
} catch (failure: JSONException) {
    Log.w(TAG, "A call content could not be read", failure)
    null
} catch (failure: IllegalArgumentException) {
    Log.w(TAG, "A call content could not be read", failure)
    null
}

internal fun stepName(signal: SignalMessage) = when (signal) {
    is SignalMessage.Offer -> "offer"
    SignalMessage.Ringing -> "ringing"
    is SignalMessage.Answer -> "answer"
    is SignalMessage.Candidate -> "candidate"
    SignalMessage.HangUp, SignalMessage.EndForEveryone -> "hangup"
    SignalMessage.Decline -> "decline"
    is SignalMessage.Members -> "members"
    is SignalMessage.Microphone -> "microphone"
}

private fun stepData(signal: SignalMessage): String = when (signal) {
    is SignalMessage.Offer -> signal.sdp
    is SignalMessage.Answer -> signal.sdp
    is SignalMessage.Candidate -> candidateText(signal)
    SignalMessage.Ringing, SignalMessage.HangUp, SignalMessage.Decline -> ""
    SignalMessage.EndForEveryone -> EVERYONE
    is SignalMessage.Members -> JSONArray(signal.keys).toString()
    is SignalMessage.Microphone -> if (signal.muted) MUTED else UNMUTED
}

private fun offerOf(json: JSONObject, sdp: String): SignalMessage.Offer {
    val starter = if (json.has("starter")) json.getString("starter") else null
    return SignalMessage.Offer(sdp, keysOf(json.optJSONArray("with")), starter)
}

// The steps that only people already connected send each other.
private fun stepAmongConnected(step: String, data: String): SignalMessage = when (step) {
    "members" -> SignalMessage.Members(keysOf(JSONArray(data)))
    "microphone" -> SignalMessage.Microphone(muted = data == MUTED)
    else -> throw IllegalArgumentException("unknown call step $step")
}

private fun keysOf(array: JSONArray?): List<String> {
    if (array == null) return emptyList()
    val keys = mutableListOf<String>()
    for (index in 0 until array.length()) keys += array.getString(index)
    return keys
}

private fun candidateText(candidate: SignalMessage.Candidate): String = JSONObject()
    .put("mid", candidate.sdpMid ?: JSONObject.NULL)
    .put("index", candidate.sdpMLineIndex)
    .put("sdp", candidate.sdp)
    .toString()

private fun candidateOf(data: String): SignalMessage.Candidate {
    val json = JSONObject(data)
    val mid = if (json.isNull("mid")) null else json.getString("mid")
    return SignalMessage.Candidate(mid, json.getInt("index"), json.getString("sdp"))
}
