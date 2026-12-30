package app.chirkut.messaging

import app.chirkut.community.Mailboxes
import app.chirkut.community.ServerException
import app.chirkut.encryption.GroupEncryption
import app.chirkut.encryption.Identity

/** The last-resort key package of one member in one community, and the count of the others. */
class KeyPackageStock(
    private val self: Identity,
    private val server: Mailboxes,
    private val store: MessagingStore
) {
    /** How many one-use key packages this phone still holds. */
    suspend fun oneUseCount(): Int =
        store.ownKeyPackages().count { !GroupEncryption.isLastResort(it.publicBytes) }

    /** Gives the last-resort key package made before to a home the member moved to. */
    suspend fun republishLastResort() {
        val kept = store.ownKeyPackages().map { it.publicBytes }
        kept.firstOrNull { GroupEncryption.isLastResort(it) }
            ?.let { server.uploadLastResortKeyPackage(it) }
    }

    /**
     * Publishes the last-resort key package, unless this phone made one before. It is kept
     * for good, so a member whose one-use packages were all taken can still be added to chats.
     */
    suspend fun publishLastResortOnce() {
        if (store.ownKeyPackages().any { GroupEncryption.isLastResort(it.publicBytes) }) return
        val keyPackage = GroupEncryption.newLastResortKeyPackage(self)
        store.saveOwnKeyPackage(keyPackage)
        try {
            server.uploadLastResortKeyPackage(keyPackage.publicBytes)
        } catch (refused: ServerException) {
            // Not kept, so the next visit tries again.
            store.deleteOwnKeyPackage(keyPackage)
            throw refused
        }
    }
}
