package app.chirkut.messaging

import org.json.JSONObject

// The decoders of the kinds that change a message or a chat: vote, reaction, name and skin.

internal fun decodeVote(json: JSONObject, id: String, at: Long): Content =
    VoteBody(id, at, json.getString("poll"), json.getInt("option"))

internal fun decodeReaction(json: JSONObject, id: String, at: Long): Content =
    ReactionBody(id, at, json.getString("target"), json.getString("emoji"))

internal fun decodeChatInfo(json: JSONObject, id: String, at: Long): Content =
    ChatInfoBody(id, at, json.getString("title"), json.getString("type"))

internal fun decodeSkin(json: JSONObject, id: String, at: Long): Content =
    SkinBody(id, at, json.getString("skin"))

internal fun decodeContact(json: JSONObject, id: String, at: Long): Content =
    ContactBody(id, at, json.getString("code"))
