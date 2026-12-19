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
        val record = current()
        val server = context.serverFor(record)
        store(AdminDecisions(server, record).withFirstRecord(server.members()))
    }

    /**
     * Saves the list, keeping this phone's own marks, and follows a change of own role. A
     * person is trusted only as far as the signed admin records support.
     */
    suspend fun store(list: MemberList) {
        val chain = replayAdminRecords(current().id, current().founderKey, list.records)
        val record = pinFounder(chain)
        val before = context.members.all()
        val mapper = MemberMapper(record.keys.secret, before.associateBy { it.memberKey })
        val fresh = list.sealed(chain).map { mapper.map(it) }
        context.members.saveAll(fresh)
        context.members.deleteOthers(fresh.map { it.memberKey })
        followOwnRole(record, fresh)
        departures.follow(departedMembers(before, fresh, record.keys.publicKey.toBase64Url()))
    }

    suspend fun approve(memberKey: ByteArray) {
        val (server, decisions) = decider()
        server.approve(memberKey, decisions.sign(AdminAction.Approve, memberKey))
        refresh()
    }

    /** Declines a person who waits, or removes a member. */
    suspend fun remove(memberKey: ByteArray) {
        val (server, decisions) = decider()
        server.remove(memberKey, decisions.sign(AdminAction.Remove, memberKey))
        refresh()
    }

    suspend fun setRole(memberKey: ByteArray, role: Role) {
        val (server, decisions) = decider()
        val action = if (role == Role.Admin) AdminAction.MakeAdmin else AdminAction.RemoveAdmin
        server.setRole(memberKey, role, decisions.sign(action, memberKey))
        refresh()
    }

    private fun decider(): Pair<ServerApi, AdminDecisions> {
        val record = current()
        val server = context.serverFor(record)
        return server to AdminDecisions(server, record)
    }

    // The first founder seen is kept, so a server cannot later swap in a different one.
    private suspend fun pinFounder(chain: AdminChain): CommunityRecord {
        val record = current()
        val founder = chain.founder
        if (record.founderKey != null || founder == null) return record
        return context.remember(record.withFounder(founder))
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
