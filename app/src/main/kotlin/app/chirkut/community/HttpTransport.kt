package app.chirkut.community

import app.chirkut.encryption.Identity

internal const val MILLIS_PER_SECOND = 1000L

/** Sends requests to one community server, signed with [identity] where they ask for it. */
class HttpTransport(origin: String, private val identity: Identity) {
    private val http = HttpClient(origin)
    val memberKey: String = identity.publicKey.toBase64Url()

    fun to(otherOrigin: String) = HttpTransport(otherOrigin, identity)

    suspend fun send(request: ApiRequest): ApiResponse =
        http.send(if (request.signed) sign(request) else request)

    private fun sign(request: ApiRequest): ApiRequest {
        val seconds = System.currentTimeMillis() / MILLIS_PER_SECOND
        val signature = "Authorization" to authorizationHeader(identity, request, seconds)
        return ApiRequest(
            request.method,
            request.path,
            request.body,
            headers = request.headers + signature
        )
    }
}
