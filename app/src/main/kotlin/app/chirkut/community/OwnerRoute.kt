package app.chirkut.community

import android.util.Log
import kotlinx.coroutines.delay

private const val TAG = "OwnerRoute"
private const val SETUP_CODE_PATH = "/owner/setup-code"
private const val FORBIDDEN = 403

// A new owner code may take a moment to reach everywhere. Wrong tries count against a limit
// of five at the server, so there are fewer tries than that.
private const val CODE_TRIES = 4
private const val CODE_WAIT_MILLIS = 3_000L

/** Asks a newly installed server for its setup code, waiting for its new owner code to work. */
internal suspend fun setupCodeOf(
    origin: String,
    ownerCode: String,
    send: suspend (origin: String, request: ApiRequest) -> ApiResponse
): String {
    repeat(CODE_TRIES - 1) {
        try {
            return requestSetupCode(origin, ownerCode, send)
        } catch (notYet: ServerException) {
            Log.i(TAG, "The owner code is not accepted yet", notYet)
            delay(CODE_WAIT_MILLIS)
        }
    }
    return requestSetupCode(origin, ownerCode, send)
}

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
        if (refused.status == FORBIDDEN) throw CommunityException(Problem.OwnerCodeRefused, refused)
        throw CommunityException(problemOf(refused), refused)
    }
}
