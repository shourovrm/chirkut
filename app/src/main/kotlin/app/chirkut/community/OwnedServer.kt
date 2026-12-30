package app.chirkut.community

import app.chirkut.storage.StoredSetting
import app.chirkut.storage.StoredSettingDao
import org.json.JSONArray
import org.json.JSONObject

private const val HOMES = "ownedHomes"

// Up to version 0.0.12 the app kept one home, in two settings.
private const val ONLY_ADDRESS = "ownedHomeAddress"
private const val ONLY_OWNER_CODE = "ownerCode"
private const val SCHEME = "https://"

/** A server this phone's owner runs: its address and the code that proves they own it. */
class OwnedServer(val origin: String, val ownerCode: String)

/**
 * The servers the person owns, kept in the settings of the encrypted database. The owner codes
 * are never logged, never kept in plain form and never backed up.
 */
class OwnedServers(private val settings: StoredSettingDao) {
    suspend fun all(): List<OwnedServer> {
        val stored = settings.value(HOMES) ?: return listOfNotNull(onlyServer())
        return JSONArray(stored).objects().map {
            OwnedServer(it.getString("origin"), it.getString("ownerCode"))
        }
    }

    /** A server that is known already gets the new owner code. */
    suspend fun remember(server: OwnedServer) {
        save(all().filter { it.origin != server.origin } + server)
    }

    /** Drops the server at [origin] and its owner code, such as after it was removed. */
    suspend fun forget(origin: String) {
        save(all().filter { it.origin != origin })
    }

    private suspend fun save(servers: List<OwnedServer>) {
        val stored = JSONArray()
        for (owned in servers) {
            stored.put(JSONObject().put("origin", owned.origin).put("ownerCode", owned.ownerCode))
        }
        settings.save(StoredSetting(HOMES, stored.toString()))
    }

    private suspend fun onlyServer(): OwnedServer? {
        val origin = settings.value(ONLY_ADDRESS)
        val ownerCode = settings.value(ONLY_OWNER_CODE)
        if (origin.isNullOrEmpty() || ownerCode.isNullOrEmpty()) return null
        return OwnedServer(origin, ownerCode)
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
