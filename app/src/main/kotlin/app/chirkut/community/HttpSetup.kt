package app.chirkut.community


import app.chirkut.encryption.Identity

/** What the one-time setup of a server needs besides the new admin's key. */
class SetupRequest(val code: String, val name: String, val profile: ByteArray)

/**
 * Creates a community with [identity] as its first admin and returns the community id.
 * The setup code works once.
 */
suspend fun setUpCommunity(origin: String, identity: Identity, request: SetupRequest): String {
    val http = HttpTransport(origin, identity)
    val body = jsonBody(
        mapOf(
            "code" to request.code,
            "name" to request.name,
            "adminKey" to http.memberKey,
            "profile" to request.profile.toBase64Url()
        )
    )
    val request = ApiRequest("POST", "/setup", body, signed = false, headers = JsonHeaders)
    val answer = http.send(request)
    return answer.json().getString("community")
}
