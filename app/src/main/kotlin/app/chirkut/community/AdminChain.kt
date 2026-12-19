package app.chirkut.community

/**
 * Who the signed admin records of a community support: [admins] and [members] as base64url
 * keys, the admins being members too. [founder] is the first admin, [length] how many records
 * were accepted and [backup] the address of the backup home the admins named, if they did.
 * [legacy] is a community that has no records at all yet: the server's list is then trusted
 * as it was before records existed.
 */
class AdminChain(
    val founder: String?,
    val admins: Set<String>,
    val members: Set<String>,
    val length: Int,
    val backup: String? = null,
    val legacy: Boolean = false
) {
    /** How a person the server lists as [listed] stands, once the records are taken into account. */
    fun standingOf(memberKey: String, listed: Standing): Standing = when {
        legacy -> listed
        memberKey !in members -> Standing.Unconfirmed
        memberKey in admins && listed == Standing.Admin -> Standing.Admin
        else -> Standing.Member
    }

    internal fun after(communityId: String, record: AdminRecord): AdminChain? {
        if (record.decision.seq != length || !record.isSignedFor(communityId)) return null
        val signer = record.signer.toBase64Url()
        val subject = record.decision.subject.toBase64Url()
        return when {
            length == 0 -> started(record.decision, signer, subject)
            !mayDecide(record.decision.action, signer, subject) -> null
            else -> decided(record.decision, subject)
        }
    }

    // The first record makes its signer an admin: the founder, who is the pinned one if known.
    // A bootstrap also lists the people the community had before records, and is accepted
    // only as the first record.
    private fun started(decision: AdminDecision, signer: String, subject: String): AdminChain? {
        val pinnedOther = founder != null && founder != signer
        if (subject != signer || pinnedOther) return null
        return when (decision.action) {
            AdminAction.MakeAdmin -> AdminChain(signer, setOf(signer), setOf(signer), 1)
            AdminAction.Bootstrap -> bootstrapped(decision.data, signer)
            else -> null
        }
    }

    private fun bootstrapped(data: String, signer: String): AdminChain? {
        val (adminText, memberText) = data.split("|").takeIf { it.size == 2 } ?: return null
        val admins = adminText.split(",").filter { it.isNotEmpty() }.toSet()
        if (signer !in admins) return null
        val members = memberText.split(",").filter { it.isNotEmpty() }.toSet() + admins
        return AdminChain(signer, admins, members, 1)
    }

    // Admins decide. A member alone may remove themself, which is leaving. Only the founder
    // can remove or demote the founder.
    private fun mayDecide(action: AdminAction, signer: String, subject: String): Boolean {
        val leaving = action == AdminAction.Remove && signer == subject && signer in members
        val againstFounder = subject == founder && signer != founder &&
            (action == AdminAction.Remove || action == AdminAction.RemoveAdmin)
        return (signer in admins || leaving) && !againstFounder
    }

    private fun decided(decision: AdminDecision, subject: String): AdminChain? = when (decision.action) {
        AdminAction.Approve -> next(admins, members + subject)
        AdminAction.MakeAdmin -> if (subject in members) next(admins + subject, members) else null
        AdminAction.RemoveAdmin -> if (subject in admins) next(admins - subject, members) else null
        AdminAction.Remove -> next(admins - subject, members - subject)
        AdminAction.AddBackup -> if (subject in admins) next(admins, members, decision.data) else null
        AdminAction.Bootstrap -> null
    }?.takeIf { it.admins.isNotEmpty() }

    private fun next(admins: Set<String>, members: Set<String>, backup: String? = this.backup) =
        AdminChain(founder, admins, members, length + 1, backup)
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
    val legacy = records.isEmpty() && pinnedFounder == null
    var chain = AdminChain(pinnedFounder, emptySet(), emptySet(), 0, legacy = legacy)
    for (record in records) {
        chain = chain.after(communityId, record) ?: break
    }
    return chain
}
