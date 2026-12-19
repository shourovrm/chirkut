package app.chirkut.community

import app.chirkut.encryption.Identity

/** The four decisions an admin takes about a person. [wire] is the word the server stores. */
enum class AdminAction(val wire: String) {
    Approve("approve"),
    Remove("remove"),
    MakeAdmin("make-admin"),
    RemoveAdmin("remove-admin");

    companion object {
        /** Null for a word this app does not know; the record then supports nothing. */
        fun fromWire(wire: String): AdminAction? = entries.firstOrNull { it.wire == wire }
    }
}

/**
 * One admin decision, signed with the deciding member's key. [seq] counts from 0 in the
 * community, so records cannot be dropped from the middle or put in another order.
 */
class AdminRecord(
    val seq: Int,
    val action: AdminAction,
    val subject: ByteArray,
    val signer: ByteArray,
    val signature: ByteArray
) {
    /** True when [signer] signed this record for the community [communityId]. */
    fun isSignedFor(communityId: String): Boolean =
        signature.isNotEmpty() &&
            Identity.verify(signer, signedText(communityId, seq, action, subject, signer), signature)
}

// The same text as recordText in server/src/community/records.ts. It carries the community
// id, so a record cannot be replayed in another community.
private fun signedText(
    communityId: String,
    seq: Int,
    action: AdminAction,
    subject: ByteArray,
    signer: ByteArray
): ByteArray {
    val subjectText = subject.toBase64Url()
    val signerText = signer.toBase64Url()
    return "chirkut-admin-record\n$communityId\n$seq\n${action.wire}\n$subjectText\n$signerText"
        .encodeToByteArray()
}

/** The decision [action] about [subject], as record number [seq], signed by [identity]. */
fun signAdminRecord(
    identity: Identity,
    communityId: String,
    seq: Int,
    action: AdminAction,
    subject: ByteArray
): AdminRecord {
    val text = signedText(communityId, seq, action, subject, identity.publicKey)
    return AdminRecord(seq, action, subject, identity.publicKey, identity.sign(text))
}
