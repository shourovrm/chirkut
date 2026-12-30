package app.chirkut.community

import app.chirkut.sample.Member
import kotlinx.coroutines.flow.map
import org.json.JSONObject

// The HTTP status that says the server has to be updated first.
internal const val UPDATE_NEEDED = 426
private const val NO_SUCH_ADDRESS = 404

class HttpMemberDirectory(private val endpoint: CommunityEndpoint) : MemberDirectory {
    override suspend fun community(): CommunityInfo {
        val answer = endpoint.http.send(ApiRequest("GET", endpoint.path(), signed = false)).json()
        val firstId = answer.optString("community").takeIf { it.isNotEmpty() }
        return CommunityInfo(
            answer.getString("name"),
            answer.getBoolean("inviteRequired"),
            firstId
        )
    }

    override suspend fun rename(name: String) {
        val body = jsonBody(mapOf("name" to name))
        try {
            endpoint.http.send(
                ApiRequest("PUT", endpoint.path("/name"), body, headers = JsonHeaders)
            )
        } catch (refused: ServerException) {
            if (refused.status != NO_SUCH_ADDRESS) throw refused
            throw ServerException(UPDATE_NEEDED, "this server renames no community yet", refused)
        }
    }

    override suspend fun join(inviteCode: String, profile: ByteArray) {
        val body = jsonBody(
            mapOf(
                "inviteCode" to inviteCode,
                "memberKey" to endpoint.http.memberKey,
                "profile" to profile.toBase64Url()
            )
        )
        endpoint.http.send(
            ApiRequest("POST", endpoint.path("/join"), body, signed = false, headers = JsonHeaders)
        )
    }

    override suspend fun members(): MemberList {
        val answer = endpoint.http.send(ApiRequest("GET", endpoint.path("/members"))).json()
        val members = answer.getJSONArray("members").objects().map { listed(it) }
        // Only an admin is sent the people who are waiting.
        val waiting = answer.optJSONArray("waiting")?.objects().orEmpty().map { person(it) }
        val records = answer.optJSONArray("records")?.objects().orEmpty()
            .mapNotNull { adminRecord(it) }
        val name = if (answer.has("name")) answer.getString("name") else null
        return MemberList(members, waiting, records, name, plans(answer))
    }

    override suspend fun approve(memberKey: ByteArray, record: AdminRecord) {
        post(endpoint.memberPath(memberKey, "approve"), mapOf("record" to recordJson(record)))
    }

    override suspend fun remove(memberKey: ByteArray, record: AdminRecord?) {
        val fields = if (record == null) emptyMap() else mapOf("record" to recordJson(record))
        post(endpoint.memberPath(memberKey, "remove"), fields)
    }

    override suspend fun setRole(memberKey: ByteArray, role: Role, record: AdminRecord) {
        val fields = mapOf("role" to role.name.lowercase(), "record" to recordJson(record))
        post(endpoint.memberPath(memberKey, "role"), fields)
    }

    override suspend fun addRecord(record: AdminRecord) {
        post(endpoint.path("/records"), mapOf("record" to recordJson(record)))
    }

    override suspend fun newInvite(terms: InviteTerms): String {
        val body = jsonBody(
            mapOf("expiresInSeconds" to terms.lifetime.seconds, "uses" to terms.people.count)
        )
        val request =
            ApiRequest("POST", endpoint.path("/invites"), body, headers = JsonHeaders)
        val answer = endpoint.http.send(request).json()
        // A server from before group invites leaves "uses" out and makes an invite for one person.
        if (answer.optInt("uses", 1) != terms.people.count) {
            throw ServerException(UPDATE_NEEDED, "this server makes no group invites yet")
        }
        return answer.getString("inviteCode")
    }

    override suspend fun updateOwnRecord(record: OwnRecord) {
        val fields = mutableMapOf<String, Any>()
        record.profile?.let { fields["profile"] = it.toBase64Url() }
        record.deliveryTokenHash?.let { fields["deliveryTokenHash"] = it.toBase64Url() }
        record.pushAddress?.let { fields["pushAddress"] = it }
        endpoint.http.send(
            ApiRequest("PUT", endpoint.path("/me"), jsonBody(fields), headers = JsonHeaders)
        )
    }

    private suspend fun post(path: String, fields: Map<String, Any>) {
        endpoint.http.send(ApiRequest("POST", path, jsonBody(fields), headers = JsonHeaders))
    }
}

private fun CommunityEndpoint.memberPath(memberKey: ByteArray, action: String) =
    path("/members/${memberKey.toBase64Url()}/$action")

private fun listed(json: JSONObject) = ListedMember(
    json.getString("key").fromBase64Url(),
    if (json.getString("role") == "admin") Role.Admin else Role.Member,
    json.getString("profile").fromBase64Url()
)

private fun plans(answer: JSONObject): HomePlans {
    val deletion = answer.optJSONObject("deletion")
    return HomePlans(
        deletion?.getLong("at") ?: 0,
        deletion?.optString("by")?.takeIf { it.isNotEmpty() },
        answer.optString("copyAskedBy").takeIf { it.isNotEmpty() }
    )
}

private fun person(json: JSONObject) = WaitingPerson(
    json.getString("key").fromBase64Url(),
    json.getString("profile").fromBase64Url()
)
