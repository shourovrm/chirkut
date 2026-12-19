package app.chirkut.community

import org.json.JSONObject

// The HTTP status that says the server has to be updated first.
internal const val UPDATE_NEEDED = 426

class HttpMemberDirectory(private val endpoint: CommunityEndpoint) : MemberDirectory {
    override suspend fun community(): CommunityInfo {
        val answer = endpoint.http.send(ApiRequest("GET", endpoint.path(), signed = false)).json()
        return CommunityInfo(answer.getString("name"), answer.getBoolean("inviteRequired"))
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
        val records = answer.optJSONArray("records")?.objects().orEmpty().mapNotNull { adminRecord(it) }
        return MemberList(members, waiting, records)
    }

    override suspend fun approve(memberKey: ByteArray, record: AdminRecord) {
        val body = jsonBody(mapOf("record" to recordJson(record)))
        endpoint.http.send(ApiRequest("POST", memberPath(memberKey, "approve"), body, headers = JsonHeaders))
    }

    override suspend fun remove(memberKey: ByteArray, record: AdminRecord) {
        val body = jsonBody(mapOf("record" to recordJson(record)))
        endpoint.http.send(ApiRequest("POST", memberPath(memberKey, "remove"), body, headers = JsonHeaders))
    }

    override suspend fun setRole(memberKey: ByteArray, role: Role, record: AdminRecord) {
        val body = jsonBody(mapOf("role" to role.name.lowercase(), "record" to recordJson(record)))
        val path = memberPath(memberKey, "role")
        endpoint.http.send(ApiRequest("POST", path, body, headers = JsonHeaders))
    }

    override suspend fun addFirstRecord(record: AdminRecord) {
        val body = jsonBody(mapOf("record" to recordJson(record)))
        endpoint.http.send(ApiRequest("POST", endpoint.path("/records"), body, headers = JsonHeaders))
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

    private fun memberPath(memberKey: ByteArray, action: String) =
        endpoint.path("/members/${memberKey.toBase64Url()}/$action")

    private fun listed(json: JSONObject) = ListedMember(
        json.getString("key").fromBase64Url(),
        if (json.getString("role") == "admin") Role.Admin else Role.Member,
        json.getString("profile").fromBase64Url()
    )

    private fun recordJson(record: AdminRecord) = JSONObject(
        mapOf(
            "seq" to record.seq,
            "action" to record.action.wire,
            "subject" to record.subject.toBase64Url(),
            "signer" to record.signer.toBase64Url(),
            "signature" to record.signature.toBase64Url()
        )
    )

    // A record with an action this app does not know is left out; the gap stops the replay there.
    private fun adminRecord(json: JSONObject): AdminRecord? {
        val action = AdminAction.fromWire(json.getString("action")) ?: return null
        return AdminRecord(
            json.getInt("seq"),
            action,
            json.getString("subject").fromBase64Url(),
            json.getString("signer").fromBase64Url(),
            json.getString("signature").fromBase64Url()
        )
    }

    private fun person(json: JSONObject) = WaitingPerson(
        json.getString("key").fromBase64Url(),
        json.getString("profile").fromBase64Url()
    )
}
