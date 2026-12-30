package app.chirkut.community

import android.util.Log
import app.chirkut.messaging.toHex
import kotlinx.coroutines.delay

private const val TAG = "CloudflareHome"
private const val ACCOUNTS = "/client/v4/accounts"
private const val WORKER = "chirkut-server"
private const val HTTPS = "https://"
private const val RELAY_KEY_ID = "TURN_KEY_ID"
private const val RELAY_KEY_SECRET = "TURN_KEY_API_TOKEN"
private const val NOT_FOUND = 404
private const val ID_CHARS = 8

// A new address takes up to a few minutes to answer everywhere.
private const val ADDRESS_TRIES = 60
private const val ADDRESS_WAIT_MILLIS = 3_000L

// The public page of a server with no community yet. It shows no code.
private const val READY_PAGE = "This server is ready"

/**
 * A home that is ready for its first community, and the code that opens its owner page. Without
 * [hasCallRelay], calls fail between phones that cannot reach each other directly.
 */
class NewHome(val setup: SetupLink, val ownerCode: String, val hasCallRelay: Boolean)

/** How far setting up a home is. */
enum class SetupStage { CodeAccepted, HomeMade, Ready }

// Names the program and nothing else, so an update cannot change the home's settings.
private val UpdateMetadata = """{"main_module":"index.js"}""".encodeToByteArray()

/**
 * Installs the community server in the person's own Cloudflare account, with the access [token]
 * they gave. [send] sends a request to an address. Functions throw ServerException, or
 * CommunityException when the person has to choose differently.
 */
class CloudflareHome(
    token: String,
    private val send: suspend (origin: String, request: ApiRequest) -> ApiResponse
) {
    private val cloudflare = CloudflareApi(token, send)

    /**
     * Can be run again after it failed half way. A home with a community is never changed: the
     * new home is made beside it, with its own name, owner code and members. [onStage] hears
     * of each stage once it is done.
     */
    suspend fun install(program: ServerProgram, onStage: (SetupStage) -> Unit = {}): NewHome {
        val account = "$ACCOUNTS/${accountId()}"
        onStage(SetupStage.CodeAccepted)
        val workers = "$account/workers"
        val subdomain = subdomain(workers)
        val installed = cloudflare.installedWorkers(workers)
        val worker = freeWorker(workers, subdomain, installed)
        val script = "$workers/scripts/$worker"
        val origin = originOf(worker, subdomain)
        if (worker !in installed) {
            cloudflare.upload(script, program)
            cloudflare.turnAddressOn(script)
        }
        onStage(SetupStage.HomeMade)
        if (worker !in installed && !isReady(origin)) throw CommunityException(Problem.Failed)
        val ownerCode = newSecret().toBase64Url()
        cloudflare.putSecret(script, "OWNER_CODE", ownerCode)
        val hasCallRelay = addCallRelay(account, worker)
        val setup = SetupLink(origin, setupCodeOf(origin, ownerCode, send))
        onStage(SetupStage.Ready)
        return NewHome(setup, ownerCode, hasCallRelay)
    }

    /** Adds a call relay to the home at [origin]. Returns whether it has one now. */
    suspend fun turnOnCalls(origin: String): Boolean =
        addCallRelay("$ACCOUNTS/${accountId()}", workerOf(origin))

    /**
     * Replaces the program of the home at [origin], and adds a call relay when it has none.
     * Its communities, settings and secrets stay. Returns whether it has a call relay now.
     */
    suspend fun update(origin: String, program: ServerProgram): Boolean {
        val account = "$ACCOUNTS/${accountId()}"
        val worker = workerIn("$account/workers", origin)
        val script = "$account/workers/scripts/$worker"
        cloudflare.upload("$script/content", ServerProgram(UpdateMetadata, program.module))
        return cloudflare.hasCallRelay(script) || addCallRelay(account, worker)
    }

    /** Deletes the home at [origin] and everything it holds. */
    suspend fun remove(origin: String) {
        val workers = "$ACCOUNTS/${accountId()}/workers"
        cloudflare.delete("$workers/scripts/${workerIn(workers, origin)}?force=true")
    }

    // The program behind [origin], which must be in the account the access belongs to.
    private suspend fun workerIn(workers: String, origin: String): String {
        val worker = workerOf(origin)
        val isInThisAccount = worker in cloudflare.installedWorkers(workers) &&
            originOf(worker, subdomain(workers)) == origin
        if (!isInThisAccount) throw CommunityException(Problem.OtherHome)
        return worker
    }

    // The first name with no home, or with a home that was left before its first community.
    private suspend fun freeWorker(
        workers: String,
        subdomain: String,
        installed: List<String>
    ): String {
        var worker = WORKER
        var number = 1
        while (worker in installed) {
            cloudflare.turnAddressOn("$workers/scripts/$worker")
            if (isReady(originOf(worker, subdomain))) return worker
            number++
            worker = "$WORKER-$number"
        }
        return worker
    }

    // Calls between phones that cannot reach each other directly go through Cloudflare's relay,
    // which needs a key of the person's own. False when Cloudflare gives none, for example
    // because Realtime is not activated: the home works without it, and the person is told.
    private suspend fun addCallRelay(account: String, worker: String): Boolean {
        val answer = try {
            cloudflare.sendJson("POST", "$account/realtime/turn_keys", mapOf("name" to worker))
        } catch (_: ServerException) {
            return false
        }
        val key = answer.getJSONObject("result")
        val script = "$account/workers/scripts/$worker"
        cloudflare.putSecret(script, RELAY_KEY_ID, key.getString("uid"))
        cloudflare.putSecret(script, RELAY_KEY_SECRET, key.getString("secret"))
        return true
    }

    private suspend fun accountId(): String {
        val accounts = cloudflare.get(ACCOUNTS).getJSONArray("result").objects()
        if (accounts.size != 1) throw CommunityException(Problem.OneAccount)
        return accounts.single().getString("id")
    }

    // All programs of the account share the subdomain. A new account has none.
    private suspend fun subdomain(workers: String): String {
        val path = "$workers/subdomain"
        return try {
            cloudflare.get(path).getJSONObject("result").getString("subdomain")
        } catch (refused: ServerException) {
            if (refused.status != NOT_FOUND) throw refused
            val name = "chirkut-" + newSecret().toHex().take(ID_CHARS)
            cloudflare.sendJson("PUT", path, mapOf("subdomain" to name))
            name
        }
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
}

private suspend fun CloudflareApi.turnAddressOn(script: String) {
    sendJson("POST", "$script/subdomain", mapOf("enabled" to true))
}

private suspend fun CloudflareApi.hasCallRelay(script: String): Boolean {
    val secrets = get("$script/secrets").getJSONArray("result").objects()
    val names = secrets.map { it.getString("name") }
    return RELAY_KEY_ID in names && RELAY_KEY_SECRET in names
}

private suspend fun CloudflareApi.installedWorkers(workers: String): List<String> =
    get("$workers/scripts").getJSONArray("result").objects().map { it.getString("id") }

private suspend fun CloudflareApi.putSecret(script: String, name: String, value: String) {
    val secret = mapOf("name" to name, "text" to value, "type" to "secret_text")
    sendJson("PUT", "$script/secrets", secret)
}

private fun workerOf(origin: String) = origin.removePrefix(HTTPS).substringBefore('.')

private fun originOf(worker: String, subdomain: String) = "$HTTPS$worker.$subdomain.workers.dev"
