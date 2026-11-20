package app.chirkut.community


import org.json.JSONArray
import org.json.JSONObject

val JsonHeaders = mapOf("Content-Type" to "application/json")

/** A request body: the given fields as a JSON object. */
fun jsonBody(fields: Map<String, Any>): ByteArray =
    JSONObject(fields).toString().encodeToByteArray()

fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }

fun JSONArray.texts(): List<String> = List(length()) { getString(it) }
