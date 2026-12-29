package app.chirkut.community

private const val SEPARATOR = ":"
private val keptPattern = Regex("""([\w-]+):(\w+):(\d+)""")

/** The newest invite of this phone, as it is kept in the settings of its community. */
class KeptInvite(val code: String, val people: InvitePeople, val endsAt: Long) {
    fun text(): String = listOf(code, people.name, endsAt).joinToString(SEPARATOR)

    companion object {
        /** Null when [text] is not a kept invite. */
        fun parse(text: String): KeptInvite? {
            val match = keptPattern.matchEntire(text) ?: return null
            val (code, people, endsAt) = match.destructured
            return KeptInvite(code, InvitePeople.valueOf(people), endsAt.toLong())
        }
    }
}
