package app.chirkut.community

import java.net.URLDecoder

private const val NAME_MAX_CHARS = 100

// The name is as URLEncoder writes it, so a text that matches can always be decoded.
private val contactPattern = Regex(
    """(https://[^/\s#?]+)/c/([\w-]{22})#contact=((?:[\w.*+-]|%[0-9A-F]{2})*)""" +
        """&key=([\w-]{43})&token=([\w-]{43})"""
)

/**
 * What one person gives another, in or out of their community, so the other can write to them:
 * https://{server}/c/{community}#contact={name}&key={key}&token={delivery token}. A browser
 * shows a page that opens it in the app. Everything after # stays on the phones.
 */
class ContactCode(
    val name: String,
    val home: CommunityAddress,
    val key: ByteArray,
    val token: ByteArray
) {
    fun text(): String = "${home.origin}/c/${home.community}#contact=${encodeField(name)}" +
        "&key=${key.toBase64Url()}&token=${token.toBase64Url()}"

    companion object {
        fun isContactCode(text: String): Boolean = contactPattern.matches(text.trim())

        /** Throws IllegalArgumentException when [text] is not a contact code. */
        fun parse(text: String): ContactCode {
            val match = requireNotNull(contactPattern.matchEntire(text.trim())) {
                "Not a contact code"
            }
            // groupValues starts with the whole match; the five parts follow it.
            val (origin, community, name) = match.groupValues.drop(1)
            val (key, token) = match.groupValues.takeLast(2)
            return ContactCode(
                URLDecoder.decode(name, "UTF-8").take(NAME_MAX_CHARS),
                CommunityAddress(origin, community),
                key.fromBase64Url(),
                token.fromBase64Url()
            )
        }
    }
}
