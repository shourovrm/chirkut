package app.chirkut.community

import app.chirkut.storage.CommunityRecord

/** Signs this member's admin decisions for one community, as the next records in its list. */
class AdminDecisions(private val server: ServerApi, private val community: CommunityRecord) {
    private val identity = identityOf(community.keys)

    /** The decision [action] about [subject], numbered after the records the server holds now. */
    suspend fun sign(action: AdminAction, subject: ByteArray): AdminRecord {
        val seq = server.members().records.size
        return signAdminRecord(identity, community.id, seq, action, subject)
    }

    /**
     * Starts the record list when it is empty and this member is the only admin: they sign
     * themself in as the founder. Returns the list as it stands after that.
     */
    suspend fun withFirstRecord(list: MemberList): MemberList {
        val admins = list.members.filter { it.role == Role.Admin }
        val onlyAdmin = admins.singleOrNull()?.key?.contentEquals(identity.publicKey) == true
        if (list.records.isNotEmpty() || !onlyAdmin) return list
        server.addFirstRecord(signAdminRecord(identity, community.id, 0, AdminAction.MakeAdmin, identity.publicKey))
        return server.members()
    }
}
