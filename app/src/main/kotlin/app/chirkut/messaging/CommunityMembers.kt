package app.chirkut.messaging

/**
 * What the chats need to know about the community's members. The people storage implements
 * it, so chats never keep a second copy of the member list.
 */
interface CommunityMembers {
    /** Every member except this one. */
    suspend fun everyone(): List<Contact>

    suspend fun contact(memberKey: ByteArray): Contact?

    suspend fun isAdmin(memberKey: ByteArray): Boolean
}
