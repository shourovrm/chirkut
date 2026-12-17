package app.chirkut.community

private val originPattern = Regex("""https://[^/\s#?]+""")
private val communityPattern = Regex("""[\w-]{22}""")

/** Where a community is: its server, such as https://chirkut.example.dev, and its id there. */
data class CommunityAddress(val origin: String, val community: String) {
    init {
        require(originPattern.matches(origin)) { "A community address starts with https://" }
        require(communityPattern.matches(community)) { "A community id has 22 characters" }
    }
}
