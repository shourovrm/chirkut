package app.chirkut.community

import app.chirkut.encryption.GroupEncryption
import app.chirkut.messaging.Messenger
import app.chirkut.storage.CommunityRecord
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val FORBIDDEN = 403
private const val KEY_PACKAGES_AT_START = 20

/** Turns a member who was let in into an active one, with a Session. */
class CommunityActivator(
    private val context: CommunityContext,
    private val homes: HomeSwitch
) {
    private val resuming = Mutex()

    /**
     * Loads the saved community and rebuilds its Session if it was active. The screen, a
     * wake-up and a reply each call this. Only the first makes a Session: two would change
     * the encrypted state of the same chats at once and make later messages unreadable.
     */
    suspend fun resume() = resuming.withLock {
        if (context.session == null) load()
    }

    private suspend fun load() {
        dropUnboundKeyPackages()
        val record = context.communities.get() ?: return
        if (record.standingOf() != Standing.Waiting) context.session = sessionFor(record)
        context.state.value = record
    }

    /**
     * Asks the server whether this member was let in. When yes, publishes the delivery
     * token hash and key packages, makes the Session and returns the member list.
     * Returns null while the member is still waiting.
     */
    suspend fun checkApproval(record: CommunityRecord): MemberList? {
        val server = context.serverFor(record)
        val listed = listedOrNull() ?: return null
        server.updateOwnRecord(OwnRecord(deliveryTokenHash = sha256(record.keys.deliveryToken)))
        val session = sessionFor(record)
        session.messenger.publishKeyPackages(KEY_PACKAGES_AT_START)
        val own = listed.members.firstOrNull { it.key.contentEquals(record.keys.publicKey) }
        checkNotNull(own) { "the member list does not include this member" }
        val standing = if (own.role == Role.Admin) Standing.Admin else Standing.Member
        context.session = session
        context.remember(record.withStanding(standing))
        return listed
    }

    /** Starts the Session of a guest, whose pass needs no approval. */
    fun activate(guest: CommunityRecord) {
        context.session = sessionFor(guest)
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
    private suspend fun listedOrNull(): MemberList? = try {
        homes.memberList()
    } catch (refused: ServerException) {
        if (refused.status == FORBIDDEN) null else throw refused
    }

    private fun sessionFor(record: CommunityRecord): Session {
        val identity = identityOf(record.keys)
        val server = context.serverFor(record)
        val home = record.address()
        val live = LiveConnection(home.origin, home.community, identity)
        return Session(identity, home, server, Messenger(identity, server, context.store), live)
    }

    /**
     * Makes a new Session when the phone moved to another home. Only the loop's visit calls
     * this, so no other part is using the old Session then.
     */
    fun followHome() {
        val record = context.state.value ?: return
        val session = context.session ?: return
        if (session.home != record.address()) context.session = sessionFor(record)
    }
}
