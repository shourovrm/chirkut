package app.chirkut.community


import app.chirkut.encryption.Identity

/**
 * ServerApi over HTTPS for one community, written against server/src/community. The three
 * parts of the interface are separate classes so each stays small.
 */
class HttpServerApi(endpoint: CommunityEndpoint) :
    ServerApi,
    MemberDirectory by HttpMemberDirectory(endpoint),
    Mailboxes by HttpMailboxes(endpoint),
    FilesAndRelays by HttpFilesAndRelays(endpoint)

/** The community [communityId] on the server at [origin], addressed as [identity]. */
fun httpServerApi(origin: String, communityId: String, identity: Identity): HttpServerApi =
    HttpServerApi(CommunityEndpoint(HttpTransport(origin, identity), communityId))
