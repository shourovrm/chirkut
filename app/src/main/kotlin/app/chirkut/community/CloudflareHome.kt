package app.chirkut.community

import android.util.Log
import app.chirkut.messaging.toHex
import kotlinx.coroutines.delay
import org.json.JSONObject

private const val TAG = "CloudflareHome"
private const val API = "https://api.cloudflare.com"
private const val ACCOUNTS = "/client/v4/accounts"
private const val WORKER = "chirkut-server"
private const val NOT_FOUND = 404
private const val ID_CHARS = 8
private const val BOUNDARY = "chirkut-home"

// A new address takes up to a few minutes to answer everywhere.
private const val ADDRESS_TRIES = 60
private const val ADDRESS_WAIT_MILLIS = 3_000L

// The public page of a server with no community yet. It shows no code.
private const val READY_PAGE = "This server is ready"

// The new owner code may take a moment to reach everywhere. Wrong tries count against a limit
// of five at the server, so there are fewer tries than that.
private const val CODE_TRIES = 4

/** A home that is ready for its first community, and the code that opens its owner page. */
class NewHome(val setup: SetupLink, val ownerCode: String)

/** The server program as it is shipped with the app, and Cloudflare's settings for it. */
class ServerProgram(val metadata: ByteArray, val module: ByteArray)

/**
 * Installs the community server in the person's own Cloudflare account, with the access [token]
 * they gave. [send] sends a request to an address. Functions throw ServerException, or
 * CommunityException when the person has to choose differently.
 */
class CloudflareHome(
    private val token: String,
    private val send: suspend (origin: String, request: ApiRequest) -> ApiResponse
) {
    /**
     * Can be run again after it failed half way. A home that is there already is never
     * replaced: its communities would lose their server.
     */
    suspend fun install(program: ServerProgram): NewHome {
        val account = "$ACCOUNTS/${accountId()}"
        val workers = "$account/workers"
        val origin = "https://$WORKER.${subdomain(workers)}.workers.dev"
        val script = "$workers/scripts/$WORKER"
        if (!isInstalled(workers)) upload(script, program)
        sendJson("POST", "$script/subdomain", mapOf("enabled" to true))
        // Before anything is changed: a home with a community keeps its owner code.
        if (!isReady(origin)) throw CommunityException(Problem.HomeExists)
        val ownerCode = newSecret().toBase64Url()
        putSecret(script, "OWNER_CODE", ownerCode)
        addCallRelay(account, script)
        return NewHome(SetupLink(origin, setupCodeOf(origin, ownerCode)), ownerCode)
    }

    // Calls between phones that cannot reach each other directly go through Cloudflare's relay,
    // which needs a key of the person's own.
    private suspend fun addCallRelay(account: String, script: String) {
        val key = sendJson("POST", "$account/realtime/turn_keys", mapOf("name" to WORKER))
            .getJSONObject("result")
        putSecret(script, "TURN_KEY_ID", key.getString("uid"))
        putSecret(script, "TURN_KEY_API_TOKEN", key.getString("secret"))
    }

    private suspend fun putSecret(script: String, name: String, value: String) {
        val secret = mapOf("name" to name, "text" to value, "type" to "secret_text")
        sendJson("PUT", "$script/secrets", secret)
    }

    private suspend fun accountId(): String {
        val accounts = get(ACCOUNTS).getJSONArray("result").objects()
        if (accounts.size != 1) throw CommunityException(Problem.OneAccount)
        return accounts.single().getString("id")
    }

    // The part of the address that all programs of the account share. A new account has none.
    private suspend fun subdomain(workers: String): String {
        val path = "$workers/subdomain"
        return try {
            get(path).getJSONObject("result").getString("subdomain")
        } catch (refused: ServerException) {
            if (refused.status != NOT_FOUND) throw refused
            val name = "chirkut-" + newSecret().toHex().take(ID_CHARS)
            sendJson("PUT", path, mapOf("subdomain" to name))
            name
        }
    }

    private suspend fun isInstalled(workers: String): Boolean =
        get("$workers/scripts").getJSONArray("result").objects().any {
            it.getString("id") == WORKER
        }

    private suspend fun upload(script: String, program: ServerProgram) {
        val type = "multipart/form-data; boundary=$BOUNDARY"
        val headers = authorization() + ("Content-Type" to type)
        send(API, ApiRequest("PUT", script, uploadBody(program), false, headers))
    }

    // False when the home has its first community already.
    private suspend fun isReady(origin: String): Boolean {
        repeat(ADDRESS_TRIES) {
            try {
                val page = send(origin, ApiRequest("GET", "/", signed = false))
                return READY_PAGE in page.body.decodeToString()
            } catch (notYet: ServerException) {
                Log.i(TAG, "The new address does not answer yet", notYet)
                delay(ADDRESS_WAIT_MILLIS)
            }
        }
        throw ServerException(NOT_REACHED, "The new address did not answer")
    }

    private suspend fun setupCodeOf(origin: String, ownerCode: String): String {
        repeat(CODE_TRIES - 1) {
            try {
                return requestSetupCode(origin, ownerCode, send)
            } catch (notYet: ServerException) {
                Log.i(TAG, "The owner code is not accepted yet", notYet)
                delay(ADDRESS_WAIT_MILLIS)
            }
        }
        return requestSetupCode(origin, ownerCode, send)
    }

    private suspend fun get(path: String): JSONObject =
        send(API, ApiRequest("GET", path, signed = false, headers = authorization())).json()

    private suspend fun sendJson(
        method: String,
        path: String,
        fields: Map<String, Any>
    ): JSONObject {
        val headers = authorization() + JsonHeaders
        return send(API, ApiRequest(method, path, jsonBody(fields), false, headers)).json()
    }

    private fun authorization() = mapOf("Authorization" to "Bearer $token")
}

/** The settings and the program as the two parts of one multipart/form-data body. */
internal fun uploadBody(program: ServerProgram): ByteArray =
    part("name=\"metadata\"", "application/json", program.metadata) +
        part(
            "name=\"index.js\"; filename=\"index.js\"",
            "application/javascript+module",
            program.module
        ) +
        "--$BOUNDARY--\r\n".encodeToByteArray()

private fun part(names: String, type: String, content: ByteArray): ByteArray {
    val head = "--$BOUNDARY\r\n" +
        "Content-Disposition: form-data; $names\r\n" +
        "Content-Type: $type\r\n\r\n"
    return head.encodeToByteArray() + content + "\r\n".encodeToByteArray()
}
