package app.chirkut.community

import android.util.Log
import app.chirkut.storage.CommunityRecord
import app.chirkut.storage.MemberRecord
import java.time.LocalDate
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val LOG_TAG = "CommunityMembers"

/** The member list kept in storage, and the admin's changes to it. */
class CommunityMembers(private val context: CommunityContext, private val departures: Departures) {
    suspend fun refresh() {
        store(context.serverFor(current()).members())
    }

    /** Saves the list, keeping this phone's own marks, and follows a change of own role. */
    suspend fun store(list: MemberList) {
        val record = current()
        val before = context.members.all()
        val mapper = MemberMapper(record.keys.secret, before.associateBy { it.memberKey })
        val fresh = list.sealed().map { mapper.map(it) }
        context.members.saveAll(fresh)
        context.members.deleteOthers(fresh.map { it.memberKey })
        followOwnRole(record, fresh)
        departures.follow(departedMembers(before, fresh, record.keys.publicKey.toBase64Url()))
    }

    suspend fun approve(memberKey: ByteArray) {
        context.serverFor(current()).approve(memberKey)
        refresh()
    }

    /** Declines a person who waits, or removes a member. */
    suspend fun remove(memberKey: ByteArray) {
        context.serverFor(current()).remove(memberKey)
        refresh()
    }

    suspend fun setRole(memberKey: ByteArray, role: Role) {
        context.serverFor(current()).setRole(memberKey, role)
        refresh()
    }

    // Each new invite replaces the one before, so they are made in the order asked for.
    private val inviting = Mutex()

    /** A new invite link; the one made before stops working. */
    suspend fun inviteLink(terms: InviteTerms): String = inviting.withLock {
        val record = current()
        val code = context.serverFor(record).newInvite(terms)
        InviteLink(record.serverAddress, record.id, code, record.keys.secret).text()
    }

    suspend fun setBlocked(memberKey: ByteArray, blocked: Boolean) {
        context.members.setBlocked(memberKey.toBase64Url(), blocked)
    }

    suspend fun setVerified(memberKey: ByteArray) {
        context.members.setVerifiedOn(memberKey.toBase64Url(), LocalDate.now().toString())
    }

    /** Forgets the community, after the server no longer lets this member in. */
    suspend fun leave() {
        Log.w(LOG_TAG, "Leaving the community: this member was removed")
        withContext(NonCancellable) {
            context.members.deleteAll()
            context.communities.delete()
            context.state.value = null
            context.session = null
        }
    }

    private suspend fun followOwnRole(record: CommunityRecord, fresh: List<MemberRecord>) {
        val own = fresh.firstOrNull { it.memberKey == record.keys.publicKey.toBase64Url() }
        val standing = own?.roleOf() ?: return
        if (record.standingOf() != Standing.Waiting && record.standingOf() != standing) {
            context.remember(record.withStanding(standing))
        }
    }

    private fun current(): CommunityRecord =
        checkNotNull(context.state.value) { "this phone is in no community" }
}
