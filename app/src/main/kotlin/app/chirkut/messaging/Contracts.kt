package app.chirkut.messaging

import app.chirkut.community.CommunityAddress
import app.chirkut.encryption.OwnKeyPackage

/** What one member needs to know about another to write to them. [home] is for an outsider. */
class Contact(
    val key: ByteArray,
    val name: String,
    val deliveryToken: ByteArray,
    val photo: SealedFile? = null,
    val home: CommunityAddress? = null
)

/**
 * A decrypted item of a chat. Each kind's fields are described in docs/messaging.md.
 * receivedAtMillis is when the server got it, told in this phone's clock.
 */
class ChatItem(
    val chatId: String,
    val senderKey: ByteArray,
    val receivedAtMillis: Long,
    val content: ByteArray
)

/**
 * What the messaging core needs stored. The storage layer implements it on the encrypted
 * database; nothing here may be kept anywhere else.
 */
interface MessagingStore {
    suspend fun groupState(chatId: String): ByteArray?

    suspend fun saveGroupState(chatId: String, state: ByteArray)

    suspend fun chatMembers(chatId: String): List<ByteArray>

    suspend fun saveChatMembers(chatId: String, memberKeys: List<ByteArray>)

    suspend fun contact(memberKey: ByteArray): Contact?

    suspend fun saveOwnKeyPackage(keyPackage: OwnKeyPackage)

    /** The unused key packages of this phone; a welcome is opened with one of them. */
    suspend fun ownKeyPackages(): List<OwnKeyPackage>

    suspend fun deleteOwnKeyPackage(keyPackage: OwnKeyPackage)

    /**
     * Keeps [item] together with the state of its chat after reading it, or neither. The item
     * cannot be decrypted a second time, so it stays in the inbox until it has been handled.
     */
    suspend fun saveReceived(item: ChatItem, chatState: ByteArray)

    /** True for a member this person blocked, and for a removed person of another community. */
    suspend fun isBlocked(memberKey: ByteArray): Boolean
}
