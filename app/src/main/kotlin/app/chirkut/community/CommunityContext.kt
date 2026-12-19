package app.chirkut.community

import app.chirkut.ChirkutApplication
import app.chirkut.StoredMembers
import app.chirkut.encryption.Identity
import app.chirkut.media.FileVault
import app.chirkut.messaging.CHAT_FILES
import app.chirkut.messaging.ChatService
import app.chirkut.messaging.ChatStorage
import app.chirkut.messaging.MessagingStore
import app.chirkut.messaging.roomMessagingStore
import app.chirkut.storage.ChirkutDatabase
import app.chirkut.storage.CommunityContacts
import app.chirkut.storage.CommunityDao
import app.chirkut.storage.CommunityKeys
import app.chirkut.storage.CommunityMemberDao
import app.chirkut.storage.CommunityRecord
import java.io.File
import java.security.SecureRandom
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext

private const val SECRET_BYTES = 32

/**
 * What the parts of CommunityService share: the application, the database of this one community,
 * and the community itself.
 */
class CommunityContext(val app: ChirkutApplication, val database: ChirkutDatabase) {
    val state = MutableStateFlow<CommunityRecord?>(null)

    val communities: CommunityDao = database.community()

    val members: CommunityMemberDao = database.communityMembers()

    private val contacts = CommunityContacts(members)

    val store: MessagingStore = database.roomMessagingStore { key -> contacts.contact(key) }

    /** The chats of this community. Null until the person has been let in. */
    @Volatile
    var chats: ChatService? = null
        private set

    /**
     * The member in this community. Null until the person has been let in. It is set before
     * [state] says so, because the screens then look for the chats.
     */
    @Volatile
    var session: Session? = null
        set(value) {
            field = value
            chats = value?.let { chatServiceFor(it) }
            app.communities.sessionChanged()
            value?.let { app.publishOwnPushAddress(it) }
        }

    private fun chatServiceFor(session: Session) = ChatService(
        ChatStorage(database),
        session,
        StoredMembers(members, session.self.publicKey),
        FileVault(File(app.filesDir, CHAT_FILES), session.home, session.server) { address ->
            members.outsiders().any { it.home == address && !it.removed }
        }
    )

    fun serverFor(record: CommunityRecord): ServerApi {
        val identity = identityOf(record.keys)
        val address = record.address()
        val other = record.otherAddress()
        return when {
            record.standingOf() == Standing.Guest ->
                httpGuestServerApi(record.serverAddress, record.id, identity)
            other == null -> httpServerApi(address.origin, address.community, identity)
            else -> BothHomes(
                httpServerApi(address.origin, address.community, identity),
                httpServerApi(other.origin, other.community, identity)
            )
        }
    }

    /** Keeps [record] in storage and in [state]. It finishes even if the screen has gone. */
    suspend fun remember(record: CommunityRecord): CommunityRecord {
        withContext(NonCancellable) {
            communities.save(record)
            state.value = record
        }
        return record
    }
}

fun identityOf(keys: CommunityKeys): Identity = Identity(keys.publicKey, keys.privateKey)

/** A fresh member key pair and delivery token for a community whose secret is [secret]. */
fun newKeys(secret: ByteArray): CommunityKeys {
    val identity = Identity.create()
    return CommunityKeys(secret, identity.publicKey, identity.privateKey, randomBytes(SECRET_BYTES))
}

fun newSecret(): ByteArray = randomBytes(SECRET_BYTES)

private fun randomBytes(count: Int): ByteArray =
    ByteArray(count).also { SecureRandom().nextBytes(it) }
