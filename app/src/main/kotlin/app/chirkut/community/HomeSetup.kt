package app.chirkut.community

import android.util.Log
import app.chirkut.ChirkutApplication
import app.chirkut.storage.StoredSetting
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.json.JSONException

private const val TAG = "HomeSetup"
private const val PENDING_SIGN_IN = "cloudflareSignIn"
private const val BAD_REQUEST = 400
private const val UNAUTHORIZED = 401
private const val FORBIDDEN = 403

// Cloudflare answers with one of these to a code that is mistyped, deleted or allows too little.
private val codeRefusals = setOf(BAD_REQUEST, UNAUTHORIZED, FORBIDDEN)

/** What the browser came back with after the Cloudflare sign-in. Empty when it was stopped. */
class SignInAnswer(val code: String, val state: String)

/**
 * Sets up a home for a community from the app: the person signs in to Cloudflare in the
 * browser, and the app installs the server in their account and gives the access back.
 */
class HomeSetup(private val app: ChirkutApplication) {
    private val settings = app.database.settings()
    private val cloudflare = HttpClient(CLOUDFLARE_SIGN_IN)

    /** The page to open in the browser. */
    suspend fun begin(): String {
        if (CLOUDFLARE_CLIENT_ID.isEmpty()) return cloudflareCodePage()
        val signIn = CloudflareSignIn.create()
        // Kept on disk, because the phone may stop the app while the browser is open.
        settings.save(StoredSetting(PENDING_SIGN_IN, signIn.saved()))
        return signIn.address()
    }

    /** Installs the home with the [answer] of the sign-in. Throws CommunityException. */
    suspend fun finish(answer: SignInAnswer): NewHome {
        val signIn = CloudflareSignIn.fromSaved(settings.value(PENDING_SIGN_IN).orEmpty())
        val isOurs = answer.state.isNotEmpty() && answer.state == signIn.state
        if (!isOurs || answer.code.isEmpty()) throw CommunityException(Problem.SignInStopped)
        settings.save(StoredSetting(PENDING_SIGN_IN, ""))
        return remembered { installWith(signIn.tokenRequest(answer.code)) }
    }

    /**
     * Installs the home with the [code] the person made at Cloudflare. The code is not stored.
     * Throws CommunityException.
     */
    suspend fun finishWithCode(code: String): NewHome = remembered { install(code) }

    /**
     * Replaces the server program of the home at [origin] with the one this app ships. The
     * [code] is not stored. Returns whether the home can carry every call. Throws
     * CommunityException.
     */
    suspend fun updateWithCode(origin: String, code: String): Boolean = cloudflareGuarded {
        cloudflareHome(code).update(origin, shippedProgram())
    }

    private suspend fun remembered(install: suspend () -> NewHome): NewHome {
        val home = cloudflareGuarded(install)
        OwnedServers(settings).remember(OwnedServer(home.setup.origin, home.ownerCode))
        return home
    }

    private suspend fun install(token: String): NewHome =
        cloudflareHome(token).install(shippedProgram())

    private fun cloudflareHome(token: String) =
        CloudflareHome(token) { origin, request -> HttpClient(origin).send(request) }

    private suspend fun installWith(tokenRequest: ApiRequest): NewHome {
        val token = cloudflare.send(tokenRequest).json().getString("access_token")
        try {
            return install(token)
        } finally {
            withContext(NonCancellable) { giveBack(token) }
        }
    }

    // The access also ends by itself, so a failure here does not undo the new home.
    private suspend fun giveBack(token: String) {
        try {
            cloudflare.send(revokeRequest(token))
        } catch (refused: ServerException) {
            Log.w(TAG, "The Cloudflare access was not given back", refused)
        }
    }

    private suspend fun shippedProgram() = withContext(Dispatchers.IO) {
        ServerProgram(asset("server/metadata.json"), asset("server/index.js"))
    }

    private fun asset(path: String): ByteArray = app.assets.open(path).use { it.readBytes() }
}

private suspend fun <T> cloudflareGuarded(request: suspend () -> T): T {
    try {
        return request()
    } catch (refused: ServerException) {
        val problem = when (refused.status) {
            NOT_REACHED -> Problem.NotReached
            in codeRefusals -> Problem.CloudflareRefused
            else -> Problem.Failed
        }
        throw CommunityException(problem, refused)
    } catch (unexpected: JSONException) {
        throw CommunityException(Problem.Failed, unexpected)
    }
}
