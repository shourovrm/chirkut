package app.chirkut.community

import app.chirkut.encryption.Identity
import app.chirkut.messaging.Messenger

/**
 * Everything needed to act as this member in the community the app is showing: the
 * member's key, the community's server and the encrypted messaging on top of it.
 * ChirkutApplication holds the current one; it is null until the person has joined.
 */
class Session(
    val self: Identity,
    val server: ServerApi,
    val messenger: Messenger,
    val live: LiveConnection
)
