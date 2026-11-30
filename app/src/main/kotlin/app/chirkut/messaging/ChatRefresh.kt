package app.chirkut.messaging

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Applies what the community loop read from the mailbox to the stored chats. The loop is the
 * only code that visits the mailbox, so nothing here fetches.
 */
class ChatRefresh(private val storage: ChatStorage, private val received: ReceivedItems) {
    private val lock = Mutex()

    suspend fun apply(items: List<ChatItem>) = lock.withLock {
        received.apply(items)
        received.nameNewChats()
        tidy()
    }

    /** Deletes the messages whose disappear time has passed. */
    suspend fun visit() = lock.withLock { tidy() }

    private suspend fun tidy() {
        storage.messages.deleteExpired(System.currentTimeMillis())
        storage.votes.deleteOrphanReactions()
    }
}
