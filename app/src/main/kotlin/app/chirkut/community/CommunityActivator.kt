package app.chirkut.community

import app.chirkut.encryption.GroupEncryption
import app.chirkut.messaging.Messenger
import app.chirkut.storage.CommunityRecord

private const val FORBIDDEN = 403
private const val KEY_PACKAGES_AT_START = 20

/** Turns a member who was let in into an active one, with a Session. */
class CommunityActivator(private val context: CommunityContext) {
    /** Loads the saved community at app start and rebuilds its Session if it was active. */
    suspend fun resume() {
        dropUnboundKeyPackages()
        val record = context.communities.get() ?: return
        context.state.value = record
        if (record.standingOf() != Standing.Waiting) context.app.session = sessionFor(record)
    }

    /**
     * Asks the server whether this member was let in. When yes, publishes the delivery
     * token hash and key packages, makes the Session and returns the member list.
     * Returns null while the member is still waiting.
     */
    suspend fun checkApproval(record: CommunityRecord): MemberList? {
        val server = context.serverFor(record)
        val listed = listedOrNull(server) ?: return null
        server.updateOwnRecord(OwnRecord(deliveryTokenHash = sha256(record.keys.deliveryToken)))
        val session = sessionFor(record)
        session.messenger.publishKeyPackages(KEY_PACKAGES_AT_START)
        val own = listed.members.firstOrNull { it.key.contentEquals(record.keys.publicKey) }
        checkNotNull(own) { "the member list does not include this member" }
        val standing = if (own.role == Role.Admin) Standing.Admin else Standing.Member
        context.remember(record.withStanding(standing))
        context.app.session = session
        return listed
    }

    // Key packages made before members were bound to their identity keys were signed with
    // random keys; no chat can join with them, so they are removed rather than migrated.
    private suspend fun dropUnboundKeyPackages() {
        for (keyPackage in context.store.ownKeyPackages()) {
            if (!GroupEncryption.isSignedWithItsIdentity(keyPackage.publicBytes)) {
                context.store.deleteOwnKeyPackage(keyPackage)
            }
        }
    }

    // The server refuses the list to someone who is not a member yet.
    private suspend fun listedOrNull(server: ServerApi): MemberList? = try {
        server.members()
    } catch (refused: ServerException) {
        if (refused.status == FORBIDDEN) null else throw refused
    }

    private fun sessionFor(record: CommunityRecord): Session {
        val identity = identityOf(record.keys)
        val server = context.serverFor(record)
        return Session(identity, server, Messenger(identity, server, context.store))
    }
}
