package app.chirkut.community


import app.chirkut.ChirkutApplication
import app.chirkut.encryption.Identity
import app.chirkut.messaging.MessagingStore
import app.chirkut.storage.CommunityDao
import app.chirkut.storage.CommunityKeys
import app.chirkut.storage.CommunityMemberDao
import app.chirkut.storage.CommunityRecord
import java.security.SecureRandom
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext

private const val SECRET_BYTES = 32

/** What the parts of CommunityService share: the application, the store and the community. */
class CommunityContext(val app: ChirkutApplication, val store: MessagingStore) {
    val state = MutableStateFlow<CommunityRecord?>(null)

    val communities: CommunityDao get() = app.database.community()

    val members: CommunityMemberDao get() = app.database.communityMembers()

    fun serverFor(record: CommunityRecord): ServerApi =
        httpServerApi(record.serverAddress, record.id, identityOf(record.keys))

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
