package app.chirkut.community

private val invitePattern =
    Regex("""https://([^/\s#?]+)/c/([\w-]{22})#invite=([\w-]+)&key=([\w-]{43})""")
private const val HTTPS = "https://"

/**
 * The link an admin shares: https://{server}/c/{community}#invite={code}&key={secret}.
 * Everything after # stays on the phones; [secret] is the community secret.
 */
class InviteLink(
    val origin: String,
    val community: String,
    val code: String,
    val secret: ByteArray
) {
    init {
        require(origin.startsWith(HTTPS)) { "A community address starts with $HTTPS" }
    }

    fun text(): String = "$origin/c/$community#invite=$code&key=${secret.toBase64Url()}"

    companion object {
        /** The first invite link in a longer text, such as a whole message, or null. */
        fun findIn(text: String): String? = invitePattern.find(text)?.value

        /** Throws IllegalArgumentException when [text] is not an invite link. */
        fun parse(text: String): InviteLink {
            val match = requireNotNull(invitePattern.matchEntire(text.trim())) {
                "Not an invite link"
            }
            // groupValues starts with the whole match; the four parts follow it.
            val (host, community, code) = match.groupValues.drop(1)
            return InviteLink(
                HTTPS + host,
                community,
                code,
                match.groupValues.last().fromBase64Url()
            )
        }
    }
}
