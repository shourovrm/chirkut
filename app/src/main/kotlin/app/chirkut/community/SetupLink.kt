package app.chirkut.community


private const val PREFIX = "chirkut://setup?"

/** The link a new server shows on its setup page: its address and the one-time code. */
class SetupLink(val origin: String, val code: String) {
    fun text(): String = PREFIX + "server=${encodeField(origin)}&code=${encodeField(code)}"

    companion object {
        const val SCHEME_PREFIX = PREFIX

        /** Throws IllegalArgumentException when [text] is not a setup link. */
        fun parse(text: String): SetupLink {
            val fields = queryOf(text.trim(), PREFIX)
            return SetupLink(fields.field("server"), fields.field("code"))
        }
    }
}
