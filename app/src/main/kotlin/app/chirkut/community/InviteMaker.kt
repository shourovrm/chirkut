package app.chirkut.community

import app.chirkut.storage.StoredSetting
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val MILLIS_PER_SECOND_OF_INVITE = 1_000L
private const val KEPT_INVITE = "keptInvite"
private const val FORBIDDEN = 403
private const val CONFLICT = 409
private val UsualTerms = InviteTerms(InviteLifetime.Week, InvitePeople.Group)

/** An invite link that people can join with, for how many and until when. */
class OpenInvite(val link: String, val people: InvitePeople, val endsAt: Long)

/** Makes the invite links an admin shares, and keeps the newest so it can be shared again. */
class InviteMaker(private val context: CommunityContext, private val backup: BackupHome) {
    // Each new invite replaces the one before, so they are made in the order asked for.
    private val inviting = Mutex()
    private val settings = context.database.settings()

    /** The link made last while people can still join with it, otherwise a new one. */
    suspend fun current(): OpenInvite = guarded {
        inviting.withLock {
            val kept = settings.value(KEPT_INVITE)?.let { KeptInvite.parse(it) }
            if (kept != null && stillOpen(kept.code)) opened(kept) else make(UsualTerms)
        }
    }

    /** A new invite link; the one made before stops working. */
    suspend fun makeNew(terms: InviteTerms): OpenInvite = guarded {
        inviting.withLock { make(terms) }
    }

    private suspend fun make(terms: InviteTerms): OpenInvite {
        val code = context.serverFor(community()).newInvite(terms)
        // The backup holds the invite's hash, when it ends and how many may use it.
        val endsIn = terms.lifetime.seconds * MILLIS_PER_SECOND_OF_INVITE
        val made = KeptInvite(code, terms.people, System.currentTimeMillis() + endsIn)
        settings.save(StoredSetting(KEPT_INVITE, made.text()))
        val hash = sha256(code.encodeToByteArray()).toBase64Url()
        backup.keepInvite("$hash:${made.endsAt}:${terms.people.count}")
        return opened(made)
    }

    // Its time may be over, another admin may have replaced it, or everyone it was for may have
    // joined. The server has no question for that, but it answers an admin who joins again: it
    // refuses a code that no longer works, and otherwise says that this member is already in.
    private suspend fun stillOpen(code: String): Boolean = try {
        context.serverFor(community()).join(code, profile = byteArrayOf(0))
        true
    } catch (refused: ServerException) {
        when (refused.status) {
            CONFLICT -> true
            FORBIDDEN -> false
            else -> throw refused
        }
    }

    private fun opened(invite: KeptInvite): OpenInvite {
        val record = community()
        val home = record.address()
        val link = InviteLink(home.origin, home.community, invite.code, record.keys.secret)
        return OpenInvite(link.text(), invite.people, invite.endsAt)
    }

    private fun community() = checkNotNull(context.state.value) {
        "this phone is in no community"
    }
}
