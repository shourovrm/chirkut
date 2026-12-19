package app.chirkut.community

private val originPattern = Regex("""https://[^/\s#?]+""")
private val communityPattern = Regex("""[\w-]{22}""")
private val addressPattern = Regex("""^(https://[^/\s#?]+)/c/([\w-]{22})$""")

/** Where a community is: its server, such as https://chirkut.example.dev, and its id there. */
data class CommunityAddress(val origin: String, val community: String) {
    init {
        require(originPattern.matches(origin)) { "A community address starts with https://" }
        require(communityPattern.matches(community)) { "A community id has 22 characters" }
    }

    /** The address as admins write it into a record: https://host/c/{community}. */
    fun text(): String = "$origin/c/$community"

    companion object {
        /** Null when [text] is not an address made by [text]. */
        fun parse(text: String): CommunityAddress? {
            val match = addressPattern.matchEntire(text) ?: return null
            return CommunityAddress(match.groupValues[1], match.groupValues[2])
        }
    }
}
