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
private const val SIGN_UP = "$CLOUDFLARE_SIGN_IN/sign-up"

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
        if (CLOUDFLARE_CLIENT_ID.isEmpty()) return SIGN_UP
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
        val home = cloudflareGuarded { installWith(signIn.tokenRequest(answer.code)) }
        OwnedServers(settings).remember(OwnedServer(home.setup.origin, home.ownerCode))
        return home
    }

    private suspend fun installWith(tokenRequest: ApiRequest): NewHome {
        val token = cloudflare.send(tokenRequest).json().getString("access_token")
        try {
            val home = CloudflareHome(token) { origin, request -> HttpClient(origin).send(request) }
            return home.install(shippedProgram())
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
        val reached = refused.status != NOT_REACHED
        throw CommunityException(if (reached) Problem.Failed else Problem.NotReached, refused)
    } catch (unexpected: JSONException) {
        throw CommunityException(Problem.Failed, unexpected)
    }
}
