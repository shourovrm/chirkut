package app.chirkut.community

private const val NOT_REACHED = 0
private const val FORBIDDEN = 403

internal fun problemOf(refused: ServerException): Problem = when (refused.status) {
    NOT_REACHED -> Problem.NotReached
    FORBIDDEN -> Problem.CodeRefused
    UPDATE_NEEDED -> Problem.UpdateNeeded
    else -> Problem.Failed
}

/** Runs a request and turns the server's refusal into a CommunityException. */
internal suspend fun <T> guarded(request: suspend () -> T): T {
    try {
        return request()
    } catch (refused: ServerException) {
        throw CommunityException(problemOf(refused), refused)
    }
}
