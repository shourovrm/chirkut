package app.chirkut.messaging

import org.json.JSONObject

// The decoders of the kinds that tell the sender how far the others got, or take a message back.

internal fun decodeRead(json: JSONObject, id: String, at: Long): Content =
    ReadBody(id, at, json.getString("upTo"))

internal fun decodeReceived(json: JSONObject, id: String, at: Long): Content =
    ReceivedBody(id, at, json.getString("upTo"))

internal fun decodeDelete(json: JSONObject, id: String, at: Long): Content =
    DeleteBody(id, at, json.getJSONArray("targets").texts())
