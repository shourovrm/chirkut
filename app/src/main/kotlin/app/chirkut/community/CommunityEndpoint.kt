package app.chirkut.community

/** One community on one server: the transport plus the community's address prefix. */
class CommunityEndpoint(val http: HttpTransport, private val communityId: String) {
    fun path(rest: String = ""): String = "/c/$communityId$rest"

    /** The community at [home], or this one when it is null. */
    fun at(home: CommunityAddress?): CommunityEndpoint =
        if (home == null) this else CommunityEndpoint(http.to(home.origin), home.community)
}
