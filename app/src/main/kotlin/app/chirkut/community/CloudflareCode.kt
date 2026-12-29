package app.chirkut.community

// What the pasted code allows: seeing the account, installing the home in it, and making a key
// for the call relay. Cloudflare leaves out a permission whose name it does not know.
private const val PERMISSIONS = """[{"key":"account_settings","type":"read"},""" +
    """{"key":"workers_scripts","type":"edit"},{"key":"realtime","type":"edit"}]"""

/** Cloudflare's page for making an account. */
const val CLOUDFLARE_SIGN_UP_PAGE = "$CLOUDFLARE_SIGN_IN/sign-up"

/** Cloudflare's page for its call relay, where the person activates Realtime with a card. */
const val CLOUDFLARE_CALLS_PAGE = "$CLOUDFLARE_SIGN_IN/?to=/:account/realtime/turn"

/**
 * Cloudflare's page for making an API token, with the permissions filled in. The person makes
 * the token there and pastes it in the app, where it is called a code.
 */
internal fun cloudflareCodePage(): String =
    "$CLOUDFLARE_SIGN_IN/profile/api-tokens?permissionGroupKeys=" + encodeField(PERMISSIONS) +
        "&accountId=*&zoneId=all&name=Chirkut"
