package app.chirkut.community

import org.json.JSONObject

private const val COMMUNITIES_PATH = "/owner/communities"
private const val UNAUTHORIZED = 401
private const val NOT_FOUND = 404

/**
 * What the owner of a home may do there, asked with the owner code. Every function throws
 * CommunityException, with Problem.UpdateNeeded when the home is older than these requests.
 */
class OwnedHome(
    val server: OwnedServer,
    private val send: suspend (origin: String, request: ApiRequest) -> ApiResponse =
        { origin, request -> HttpClient(origin).send(request) }
) {
    suspend fun communities(): List<HomeCommunity> = ownerGuarded {
        val request = ApiRequest("GET", COMMUNITIES_PATH, signed = false, headers = authorization())
        ask(request).json().getJSONArray("communities").objects().map(::homeCommunity)
    }

    /**
     * Returns when the community ends, or null when it is deleted already. [by] is the member
     * key of the person who deletes it, when they are in it.
     */
    suspend fun delete(id: String, by: String? = null): Long? = ownerGuarded {
        val fields = if (by == null) emptyMap() else mapOf("by" to by)
        try {
            val answer = post(id, "delete", fields).json()
            if (answer.optBoolean("deleted")) null else answer.getLong("deletesAt")
        } catch (refused: ServerException) {
            // The home no longer lists it: an earlier try deleted it.
            if (refused.status != NOT_FOUND) throw refused
            null
        }
    }

    suspend fun keep(id: String) {
        ownerGuarded { post(id, "keep", emptyMap()) }
    }

    suspend fun answerCopy(id: String, approve: Boolean) {
        ownerGuarded { post(id, "backup", mapOf("approve" to approve)) }
    }

    private suspend fun post(id: String, action: String, fields: Map<String, Any>): ApiResponse {
        val path = "$COMMUNITIES_PATH/$id/$action"
        val headers = authorization() + JsonHeaders
        return ask(ApiRequest("POST", path, jsonBody(fields), false, headers))
    }

    private fun authorization() = mapOf("Authorization" to "Bearer ${server.ownerCode}")

    private suspend fun ask(request: ApiRequest): ApiResponse = try {
        send(server.origin, request)
    } catch (refused: ServerException) {
        // A home from before these requests takes them for its owner page, which wants a
        // sign-in.
        if (refused.status != UNAUTHORIZED) throw refused
        throw ServerException(UPDATE_NEEDED, "this home has to be updated first", refused)
    }
}

private fun homeCommunity(json: JSONObject) = HomeCommunity(
    json.getString("id"),
    json.getString("name"),
    json.getInt("members"),
    json.getBoolean("isCopy"),
    json.optLong("deletesAt"),
    json.optString("copyAskedBy").takeIf { it.isNotEmpty() }
)
