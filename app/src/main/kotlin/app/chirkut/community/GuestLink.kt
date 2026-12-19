package app.chirkut.community

import java.net.URLDecoder

// The name is as URLEncoder writes it, so a text that matches can always be decoded.
private val guestPattern = Regex(
    """(https://[^/\s#?]+)/c/([\w-]{22})#guest=([\w-]{43})&name=((?:[\w.*+-]|%[0-9A-F]{2})*)""" +
        """&key=([\w-]{43})&token=([\w-]{43})"""
)

private const val NAME_MAX_CHARS = 100

// The name, key and token: the last three parts of the link.
private const val MEMBER_FIELDS = 3

/**
 * What a member gives to a person who is in no community, to chat for a while:
 * https://{server}/c/{community}#guest={pass}&name={name}&key={key}&token={delivery token}.
 * The pass lets the guest take a mailbox on the member's server; the rest is the [member]'s own
 * contact code. Everything after # stays on the phones.
 */
class GuestLink(val pass: String, val member: ContactCode) {
    fun text(): String = "${member.home.origin}/c/${member.home.community}#guest=$pass" +
        "&name=${encodeField(member.name)}&key=${member.key.toBase64Url()}" +
        "&token=${member.token.toBase64Url()}"

    companion object {
        fun isGuestLink(text: String): Boolean = guestPattern.matches(text.trim())

        /** Throws IllegalArgumentException when [text] is not a guest link. */
        fun parse(text: String): GuestLink {
            val match = requireNotNull(guestPattern.matchEntire(text.trim())) {
                "Not a guest link"
            }
            val (origin, community, pass) = match.destructured
            val (name, key, token) = match.groupValues.takeLast(MEMBER_FIELDS)
            val member = ContactCode(
                URLDecoder.decode(name, "UTF-8").take(NAME_MAX_CHARS),
                CommunityAddress(origin, community),
                key.fromBase64Url(),
                token.fromBase64Url()
            )
            return GuestLink(pass, member)
        }
    }
}
