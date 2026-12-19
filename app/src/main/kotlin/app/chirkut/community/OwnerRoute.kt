package app.chirkut.community

private const val SETUP_CODE_PATH = "/owner/setup-code"
private const val FORBIDDEN = 403

/**
 * Asks the server at [origin] for a one-time setup code. Only the holder of the [ownerCode] is
 * given one: the server's public page shows none. Throws ServerException.
 */
internal suspend fun requestSetupCode(
    origin: String,
    ownerCode: String,
    send: suspend (origin: String, request: ApiRequest) -> ApiResponse
): String {
    val headers = mapOf("Authorization" to "Bearer $ownerCode")
    val request = ApiRequest("POST", SETUP_CODE_PATH, signed = false, headers = headers)
    return send(origin, request).json().getString("code")
}

internal suspend fun <T> ownerGuarded(request: suspend () -> T): T {
    try {
        return request()
    } catch (refused: ServerException) {
        val problem = if (refused.status == FORBIDDEN) Problem.OwnerCodeRefused else problemOf(refused)
        throw CommunityException(problem, refused)
    }
}
