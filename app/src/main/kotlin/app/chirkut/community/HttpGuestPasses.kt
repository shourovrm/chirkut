package app.chirkut.community

class HttpGuestPasses(private val endpoint: CommunityEndpoint) : GuestPasses {
    override suspend fun newGuestPass(lifetime: GuestLifetime): NewGuestPass {
        val body = jsonBody(mapOf("days" to lifetime.days))
        val request = ApiRequest("POST", endpoint.path("/guests"), body, headers = JsonHeaders)
        val answer = endpoint.http.send(request).json()
        return NewGuestPass(answer.getString("pass"), answer.getLong("expiresAt"))
    }

    override suspend fun guestPasses(): List<ListedGuest> {
        val answer = endpoint.http.send(ApiRequest("GET", endpoint.path("/guests"))).json()
        return answer.getJSONArray("guests").objects().map {
            val key = if (it.isNull("guestKey")) null else it.getString("guestKey").fromBase64Url()
            ListedGuest(key, it.getLong("expiresAt"))
        }
    }

    override suspend fun endGuestPass(guestKey: ByteArray) {
        endpoint.http.send(
            ApiRequest("POST", endpoint.path("/guests/${guestKey.toBase64Url()}/end"))
        )
    }

    // The guest has no signature of this community yet: the pass stands for one.
    override suspend fun redeemGuestPass(pass: String, deliveryTokenHash: ByteArray) {
        val body = jsonBody(
            mapOf(
                "pass" to pass,
                "publicKey" to endpoint.http.memberKey,
                "deliveryTokenHash" to deliveryTokenHash.toBase64Url()
            )
        )
        val request = ApiRequest(
            "POST",
            endpoint.path("/guests/redeem"),
            body,
            signed = false,
            headers = JsonHeaders
        )
        endpoint.http.send(request)
    }
}
