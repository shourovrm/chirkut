package app.chirkut.community

import app.chirkut.storage.StoredSetting
import app.chirkut.storage.StoredSettingDao

private const val ADDRESS = "ownedHomeAddress"
private const val OWNER_CODE = "ownerCode"
private const val SCHEME = "https://"

/** A server this phone's owner runs: its address and the code that proves they own it. */
class OwnedServer(val origin: String, val ownerCode: String)

/**
 * The server the person owns, kept in the settings of the encrypted database. The owner code
 * is never logged, never kept in plain form and never backed up.
 */
class OwnedServers(private val settings: StoredSettingDao) {
    suspend fun current(): OwnedServer? {
        val origin = settings.value(ADDRESS)
        val ownerCode = settings.value(OWNER_CODE)
        if (origin.isNullOrEmpty() || ownerCode.isNullOrEmpty()) return null
        return OwnedServer(origin, ownerCode)
    }

    suspend fun remember(server: OwnedServer) {
        settings.save(StoredSetting(ADDRESS, server.origin))
        settings.save(StoredSetting(OWNER_CODE, server.ownerCode))
    }
}

/** The address as the app uses it, from what a person typed. Null when it is not an address. */
fun serverOrigin(typed: String): String? {
    val text = typed.trim().trimEnd('/')
    val origin = if ("://" in text) text else SCHEME + text
    val host = origin.removePrefix(SCHEME)
    val isHost = origin.startsWith(SCHEME) &&
        host.isNotEmpty() &&
        host.none { it == '/' || it.isWhitespace() }
    return if (isHost) origin else null
}

/**
 * Asks the server for a one-time link to start a community. Throws CommunityException, with
 * Problem.OwnerCodeRefused when the server does not accept the owner code.
 */
suspend fun OwnedServer.newSetupLink(
    send: suspend (origin: String, request: ApiRequest) -> ApiResponse = { origin, request ->
        HttpClient(origin).send(request)
    }
): SetupLink = ownerGuarded { SetupLink(origin, requestSetupCode(origin, ownerCode, send)) }
