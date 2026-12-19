package app.chirkut.community

import app.chirkut.storage.CommunityRecord

/**
 * This member's admin decisions for the current community. Each is signed as the next record
 * and sent with the change it belongs to. The first decision of a community from before
 * records starts them: see [started].
 */
class AdminDecisions(private val context: CommunityContext) {
    suspend fun approve(memberKey: ByteArray) {
        decide(AdminAction.Approve, memberKey) { server, record -> server.approve(memberKey, record) }
    }

    /** Declines a person who waits, or removes a member. */
    suspend fun remove(memberKey: ByteArray) {
        decide(AdminAction.Remove, memberKey) { server, record -> server.remove(memberKey, record) }
    }

    suspend fun setRole(memberKey: ByteArray, role: Role) {
        val action = if (role == Role.Admin) AdminAction.MakeAdmin else AdminAction.RemoveAdmin
        decide(action, memberKey) { server, record -> server.setRole(memberKey, role, record) }
    }

    /** Names the backup home the owner of the main server agreed to. */
    suspend fun nameBackup(address: String) {
        val community = current()
        val own = community.keys.publicKey
        val record = signed(community, AdminAction.AddBackup, own, address)
        context.serverFor(community).addRecord(record)
    }

    /**
     * When the records are not started and this member is the only admin, they sign themself
     * in as the founder. Returns the list as it stands after that.
     */
    suspend fun startedByFounder(list: MemberList): MemberList {
        val soleAdmin = list.members.count { it.role == Role.Admin } == 1
        return if (soleAdmin) started(current(), list) else list
    }

    private suspend fun decide(
        action: AdminAction,
        subject: ByteArray,
        send: suspend (ServerApi, AdminRecord) -> Unit
    ) {
        val community = current()
        send(context.serverFor(community), signed(community, action, subject))
    }

    private suspend fun signed(
        community: CommunityRecord,
        action: AdminAction,
        subject: ByteArray,
        data: String = ""
    ): AdminRecord {
        val list = started(community, context.serverFor(community).members())
        val decision = AdminDecision(list.records.size, action, subject, data)
        return signAdminRecord(identityOf(community.keys), community.id, decision)
    }

    // A community from before records has none. Whoever of its admins acts first starts them:
    // a lone admin as the founder, one of several with a bootstrap that lists the admins and
    // members as they stand, which phones accept once.
    private suspend fun started(community: CommunityRecord, list: MemberList): MemberList {
        val own = community.keys.publicKey
        val admins = list.members.filter { it.role == Role.Admin }
        val isAdmin = admins.any { it.key.contentEquals(own) }
        if (list.records.isNotEmpty() || !isAdmin) return list
        val decision = if (admins.size == 1) {
            AdminDecision(0, AdminAction.MakeAdmin, own)
        } else {
            val data = bootstrapData(admins.map { it.key }, list.members.map { it.key })
            AdminDecision(0, AdminAction.Bootstrap, own, data)
        }
        val server = context.serverFor(community)
        server.addRecord(signAdminRecord(identityOf(community.keys), community.id, decision))
        return server.members()
    }

    private fun current(): CommunityRecord =
        checkNotNull(context.state.value) { "this phone is in no community" }
}
