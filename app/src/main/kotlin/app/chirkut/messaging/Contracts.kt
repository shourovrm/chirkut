package app.chirkut.messaging

import app.chirkut.encryption.OwnKeyPackage

/** What one member needs to know about another to write to them. */
class Contact(
    val key: ByteArray,
    val name: String,
    val deliveryToken: ByteArray,
    val photo: SealedFile? = null
)

/** A decrypted item of a chat. Each kind's fields are described in docs/messaging.md. */
class ChatItem(
    val chatId: String,
    val senderKey: ByteArray,
    val sentAtMillis: Long,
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

    suspend fun saveReceived(item: ChatItem)
}
