package app.chirkut.community

import app.chirkut.encryption.Identity

/**
 * ServerApi over HTTPS for one community, written against server/src/community. The parts of
 * the interface are separate classes so each stays small.
 */
class HttpServerApi(endpoint: CommunityEndpoint, mailboxes: Mailboxes = HttpMailboxes(endpoint)) :
    ServerApi,
    MemberDirectory by HttpMemberDirectory(endpoint),
    Mailboxes by mailboxes,
    FilesAndRelays by HttpFilesAndRelays(endpoint),
    GuestPasses by HttpGuestPasses(endpoint),
    BackupHomes by HttpBackupHomes(endpoint)

/** The community [communityId] on the server at [origin], addressed as [identity]. */
fun httpServerApi(origin: String, communityId: String, identity: Identity): HttpServerApi =
    HttpServerApi(CommunityEndpoint(HttpTransport(origin, identity), communityId))

/** The same community as a guest: the mailbox is the guest's, the rest is refused by the server. */
fun httpGuestServerApi(origin: String, communityId: String, identity: Identity): HttpServerApi {
    val endpoint = CommunityEndpoint(HttpTransport(origin, identity), communityId)
    return HttpServerApi(endpoint, HttpGuestMailboxes(endpoint))
}
