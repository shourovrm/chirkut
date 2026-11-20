package app.chirkut.community


/** One community on one server: the transport plus the community's address prefix. */
class CommunityEndpoint(val http: HttpTransport, private val communityId: String) {
    fun path(rest: String = ""): String = "/c/$communityId$rest"
}
