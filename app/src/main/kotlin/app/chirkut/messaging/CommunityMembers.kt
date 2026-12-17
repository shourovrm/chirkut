package app.chirkut.messaging

import app.chirkut.community.ContactCode

/**
 * What the chats need to know about the community's members. The people storage implements
 * it, so chats never keep a second copy of the member list.
 */
interface CommunityMembers {
    /** Every member except this one. */
    suspend fun everyone(): List<Contact>

    suspend fun contact(memberKey: ByteArray): Contact?

    suspend fun isAdmin(memberKey: ByteArray): Boolean

    /** The people of other communities this member exchanged contact codes with. */
    suspend fun outsiders(): List<Contact>

    /** Keeps a person of another community, also one who was removed before. */
    suspend fun saveOutsider(code: ContactCode)

    /** Nothing the person sends is shown from now on, until their code is scanned again. */
    suspend fun removeOutsider(memberKey: ByteArray)
}
