package app.chirkut.messaging

import android.util.Log
import app.chirkut.community.ServerException
import app.chirkut.community.Session
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val TAG = "ChatRefresh"
private const val LOW_KEY_PACKAGES = 5
private const val NEW_KEY_PACKAGES = 20

/** One visit to the mailbox: fetch, apply, tidy up. Two visits never run at once. */
class ChatRefresh(
    private val storage: ChatStorage,
    private val session: Session,
    private val received: ReceivedItems
) {
    private val lock = Mutex()

    suspend fun visit() = lock.withLock {
        try {
            val collected = session.messenger.collect()
            if (collected.unreadable.isNotEmpty()) {
                Log.w(TAG, collected.unreadable.size.toString() + " messages could not be read")
            }
            received.apply(collected.items)
            received.nameNewChats()
            storage.messages.deleteExpired(System.currentTimeMillis())
            replenishKeyPackages()
        } catch (e: ServerException) {
            Log.w(TAG, "the mailbox could not be reached", e)
        }
    }

    // docs/messaging.md: publish more when fewer than 5 remain.
    private suspend fun replenishKeyPackages() {
        if (storage.keyPackages.all().size < LOW_KEY_PACKAGES) {
            session.messenger.publishKeyPackages(NEW_KEY_PACKAGES)
        }
    }
}
