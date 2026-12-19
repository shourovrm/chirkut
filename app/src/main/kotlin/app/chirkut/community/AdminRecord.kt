package app.chirkut.community

import app.chirkut.encryption.Identity

/**
 * The four decisions an admin takes about a person, the start of the records for a community
 * that had several admins before records existed, and the naming of its backup home. [wire]
 * is the word the server stores.
 */
enum class AdminAction(val wire: String) {
    Approve("approve"),
    Remove("remove"),
    MakeAdmin("make-admin"),
    RemoveAdmin("remove-admin"),
    Bootstrap("bootstrap"),
    AddBackup("add-backup");

    companion object {
        /** Null for a word this app does not know; the record then supports nothing. */
        fun fromWire(wire: String): AdminAction? = entries.firstOrNull { it.wire == wire }
    }
}

/**
 * What a record says. [seq] counts from 0 in the community, so records cannot be dropped from
 * the middle or put in another order. [data] is the backup address of AddBackup, or the
 * people a Bootstrap lists (see [bootstrapData]); empty for the rest.
 */
class AdminDecision(
    val seq: Int,
    val action: AdminAction,
    val subject: ByteArray,
    val data: String = ""
)

/** One admin decision, signed with the deciding member's key. */
class AdminRecord(val decision: AdminDecision, val signer: ByteArray, val signature: ByteArray) {
    /** True when [signer] signed this record for the community [communityId]. */
    fun isSignedFor(communityId: String): Boolean =
        signature.isNotEmpty() && Identity.verify(signer, signedText(communityId), signature)

    // The same text as recordText in server/src/community/records.ts. It carries the community
    // id, so a record cannot be replayed in another community.
    internal fun signedText(communityId: String): ByteArray {
        val subject = decision.subject.toBase64Url()
        val signer = signer.toBase64Url()
        val header = "chirkut-admin-record\n$communityId\n${decision.seq}\n${decision.action.wire}"
        return "$header\n$subject\n$signer\n${decision.data}".encodeToByteArray()
    }
}

/** [decision] as a record of [communityId], signed by [identity]. */
fun signAdminRecord(identity: Identity, communityId: String, decision: AdminDecision): AdminRecord {
    val unsigned = AdminRecord(decision, identity.publicKey, ByteArray(0))
    val signature = identity.sign(unsigned.signedText(communityId))
    return AdminRecord(decision, identity.publicKey, signature)
}

/** The data of a Bootstrap: the admin keys, then the member keys, as the server expects it. */
fun bootstrapData(admins: List<ByteArray>, members: List<ByteArray>): String {
    val adminKeys = admins.joinToString(",") { it.toBase64Url() }
    val memberKeys = members.joinToString(",") { it.toBase64Url() }
    return "$adminKeys|$memberKeys"
}
