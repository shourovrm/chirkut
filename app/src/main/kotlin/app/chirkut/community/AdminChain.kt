package app.chirkut.community

/**
 * Who the signed admin records of a community support: [admins] and [members] as base64url
 * keys, the admins being members too. [founder] is the first admin, [length] how many
 * records were accepted.
 */
class AdminChain(
    val founder: String?,
    val admins: Set<String>,
    val members: Set<String>,
    val length: Int
) {
    /** How a person the server lists as [listed] stands, once the records are taken into account. */
    fun standingOf(memberKey: String, listed: Standing): Standing = when {
        memberKey !in members -> Standing.Unconfirmed
        memberKey in admins && listed == Standing.Admin -> Standing.Admin
        else -> Standing.Member
    }

    internal fun after(communityId: String, record: AdminRecord): AdminChain? {
        if (record.seq != length || !record.isSignedFor(communityId)) return null
        val signer = record.signer.toBase64Url()
        val subject = record.subject.toBase64Url()
        return when {
            length == 0 -> founded(record, signer, subject)
            !mayDecide(record.action, signer, subject) -> null
            else -> decided(record.action, subject)
        }
    }

    // The first record makes its signer an admin: the founder, who is the pinned one if known.
    private fun founded(record: AdminRecord, signer: String, subject: String): AdminChain? {
        val genesis = record.action == AdminAction.MakeAdmin && signer == subject
        if (!genesis || (founder != null && founder != signer)) return null
        return AdminChain(signer, setOf(signer), setOf(signer), 1)
    }

    // Admins decide. A member alone may remove themself, which is leaving.
    private fun mayDecide(action: AdminAction, signer: String, subject: String): Boolean =
        signer in admins || (action == AdminAction.Remove && signer == subject && signer in members)

    private fun decided(action: AdminAction, subject: String): AdminChain? = when (action) {
        AdminAction.Approve -> next(admins, members + subject)
        AdminAction.MakeAdmin -> if (subject in members) next(admins + subject, members) else null
        AdminAction.RemoveAdmin -> if (subject in admins) next(admins - subject, members) else null
        AdminAction.Remove -> next(admins - subject, members - subject)
    }?.takeIf { it.admins.isNotEmpty() }

    private fun next(admins: Set<String>, members: Set<String>) =
        AdminChain(founder, admins, members, length + 1)
}

/**
 * Replays [records] from the founder. [pinnedFounder] is the founder this phone saw first, or
 * null before that. The replay stops at the first record that does not hold, so a forged or
 * unsigned record, and everything after it, supports nothing.
 */
fun replayAdminRecords(
    communityId: String,
    pinnedFounder: String?,
    records: List<AdminRecord>
): AdminChain {
    var chain = AdminChain(pinnedFounder, emptySet(), emptySet(), 0)
    for (record in records) {
        chain = chain.after(communityId, record) ?: break
    }
    return chain
}
