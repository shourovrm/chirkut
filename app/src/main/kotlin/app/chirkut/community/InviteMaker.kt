package app.chirkut.community

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val MILLIS_PER_SECOND_OF_INVITE = 1_000L

/** Makes the invite links an admin shares. */
class InviteMaker(private val context: CommunityContext, private val backup: BackupHome) {
    // Each new invite replaces the one before, so they are made in the order asked for.
    private val inviting = Mutex()

    /** A new invite link; the one made before stops working. */
    suspend fun link(terms: InviteTerms): String = inviting.withLock {
        val record = checkNotNull(context.state.value) { "this phone is in no community" }
        val code = context.serverFor(record).newInvite(terms)
        // The backup holds the invite's hash, when it ends and how many may use it.
        val endsIn = terms.lifetime.seconds * MILLIS_PER_SECOND_OF_INVITE
        val endsAt = System.currentTimeMillis() + endsIn
        val hash = sha256(code.encodeToByteArray()).toBase64Url()
        backup.keepInvite("$hash:$endsAt:${terms.people.count}")
        val home = record.address()
        InviteLink(home.origin, home.community, code, record.keys.secret).text()
    }
}
