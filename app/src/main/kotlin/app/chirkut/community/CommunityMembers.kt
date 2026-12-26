package app.chirkut.community

import android.util.Log
import app.chirkut.messaging.followMemberNames
import app.chirkut.storage.CommunityRecord
import app.chirkut.storage.MemberMarks
import app.chirkut.storage.MemberRecord
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

private const val LOG_TAG = "CommunityMembers"

/** The member list kept in storage, and the admin's changes to it. */
class CommunityMembers(
    private val context: CommunityContext,
    private val departures: Departures,
    private val homes: HomeSwitch,
    private val backup: BackupHome
) {
    private val decisions = AdminDecisions(context)

    /** Fetches and saves the list. Returns it as the server sent it. */
    suspend fun refresh(): MemberList {
        val list = context.serverFor(current()).members()
        store(list)
        return list
    }

    /**
     * An admin's upkeep of the signed records and the backup home. A server from before them
     * refuses it, so it runs after everything that works with any server.
     */
    suspend fun keepAdminRecords(list: MemberList) {
        // A lone admin signs themself in as the founder first: until then the records count
        // nobody as an admin, this member included.
        val started = decisions.startedByFounder(list)
        if (started.records.size != list.records.size) store(started)
        if (current().standingOf() == Standing.Admin) backup.follow(decisions, started)
    }

    /**
     * Saves the list, keeping this phone's own marks, and follows a change of own role and of
     * the community's name. A person is trusted only as far as the signed admin records support.
     */
    suspend fun store(list: MemberList) {
        val chain = replayAdminRecords(current().id, current().home.founderKey, list.records)
        val arrived = homes.listArrived(chain, list.records.size)
        val name = list.communityName ?: arrived.name
        val record =
            if (name == arrived.name) arrived else context.remember(arrived.withName(name))
        val before = context.members.all()
        val mapper = MemberMapper(record.keys.secret, before.associateBy { it.memberKey })
        val fresh = list.sealed(chain).map { mapper.map(it) }
        context.members.saveAll(fresh)
        context.members.deleteOthers(fresh.map { it.memberKey })
        followOwnRole(record, fresh)
        departures.follow(departedMembers(before, fresh, record.keys.publicKey.toBase64Url()))
    }

    /** Gives the community another name, for every member. */
    suspend fun rename(name: String) {
        context.serverFor(current()).rename(name)
        refresh()
    }

    suspend fun approve(memberKey: ByteArray) {
        decisions.approve(memberKey)
        refresh()
    }

    /** Declines a person who waits, or removes a member. */
    suspend fun remove(memberKey: ByteArray) {
        decisions.remove(memberKey)
        refresh()
    }

    suspend fun setRole(memberKey: ByteArray, role: Role) {
        decisions.setRole(memberKey, role)
        refresh()
    }

    /** Changes what this phone notes about a member. */
    suspend fun mark(memberKey: ByteArray, change: (MemberMarks) -> MemberMarks) {
        val member = context.members.byKey(memberKey.toBase64Url()) ?: return
        val marks = change(member.marks)
        val marked = MemberRecord(member.memberKey, member.profile, member.role, marks)
        context.members.saveAll(listOf(marked))
        context.chats?.followMemberNames()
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
