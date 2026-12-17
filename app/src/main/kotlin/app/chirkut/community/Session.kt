package app.chirkut.community

import app.chirkut.encryption.Identity
import app.chirkut.messaging.Messenger

/**
 * Everything needed to act as this member in one community: the member's key, the
 * community's server and the encrypted messaging on top of it.
 */
class Session(
    val self: Identity,
    val home: CommunityAddress,
    val server: ServerApi,
    val messenger: Messenger,
    val live: LiveConnection
)
