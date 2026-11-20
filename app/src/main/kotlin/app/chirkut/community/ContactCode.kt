package app.chirkut.community


private const val PREFIX = "chirkut://contact?"

/**
 * What one person gives another, in or out of their community, so the other can write to
 * them: the community's address, the person's key and their delivery token.
 */
class ContactCode(
    val origin: String,
    val community: String,
    val key: ByteArray,
    val token: ByteArray
) {
    fun text(): String = PREFIX +
        "server=${encodeField(origin)}&c=$community" +
        "&key=${key.toBase64Url()}&token=${token.toBase64Url()}"

    companion object {
        /** Throws IllegalArgumentException when [text] is not a contact code. */
        fun parse(text: String): ContactCode {
            val fields = queryOf(text.trim(), PREFIX)
            return ContactCode(
                fields.field("server"),
                fields.field("c"),
                fields.field("key").fromBase64Url(),
                fields.field("token").fromBase64Url()
            )
        }
    }
}
