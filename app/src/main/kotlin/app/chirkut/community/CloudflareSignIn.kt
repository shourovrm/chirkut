package app.chirkut.community

/**
 * The id Cloudflare gave this app when it was registered there (docs/server.md). It is not a
 * secret. While it is empty, Begin opens Cloudflare's sign-up page and the home is set up by hand.
 */
const val CLOUDFLARE_CLIENT_ID = ""

const val CLOUDFLARE_SIGN_IN = "https://dash.cloudflare.com"
private const val REDIRECT = "chirkut://cloudflare"

// What the person allows: seeing which account they chose, installing the home in it, and making
// a key for the call relay.
private const val SCOPES = "account-settings.read workers-scripts.write realtime.write"
private val FormHeaders = mapOf("Content-Type" to "application/x-www-form-urlencoded")

/**
 * One sign-in to Cloudflare in the browser (OAuth with PKCE, RFC 7636). [state] shows that the
 * answer belongs to this sign-in. Only whoever knows [verifier] can use the answer.
 */
class CloudflareSignIn(val state: String, private val verifier: String) {
    fun address(): String = CLOUDFLARE_SIGN_IN + "/oauth2/auth?" + form(
        "response_type" to "code",
        "client_id" to CLOUDFLARE_CLIENT_ID,
        "redirect_uri" to REDIRECT,
        "scope" to SCOPES,
        "state" to state,
        "code_challenge" to challengeOf(verifier),
        "code_challenge_method" to "S256"
    )

    /** The request that trades the [code] from the browser for an access token. */
    fun tokenRequest(code: String): ApiRequest = formRequest(
        "/oauth2/token",
        "grant_type" to "authorization_code",
        "client_id" to CLOUDFLARE_CLIENT_ID,
        "redirect_uri" to REDIRECT,
        "code" to code,
        "code_verifier" to verifier
    )

    /** The sign-in as one text, to keep while the browser is open. */
    fun saved(): String = "$state $verifier"

    companion object {
        fun create() = CloudflareSignIn(newSecret().toBase64Url(), newSecret().toBase64Url())

        fun fromSaved(text: String) =
            CloudflareSignIn(text.substringBefore(' '), text.substringAfter(' '))
    }
}

internal fun challengeOf(verifier: String): String =
    sha256(verifier.encodeToByteArray()).toBase64Url()

/** The request that ends the access of [token]. */
internal fun revokeRequest(token: String): ApiRequest =
    formRequest("/oauth2/revoke", "client_id" to CLOUDFLARE_CLIENT_ID, "token" to token)

private fun formRequest(path: String, vararg fields: Pair<String, String>) =
    ApiRequest("POST", path, form(*fields).encodeToByteArray(), false, FormHeaders)

private fun form(vararg fields: Pair<String, String>): String =
    fields.joinToString("&") { (name, value) -> name + "=" + encodeField(value) }
