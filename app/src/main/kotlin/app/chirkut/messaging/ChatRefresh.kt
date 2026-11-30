package app.chirkut.messaging

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Applies what the community loop read from the mailbox to the stored chats. The loop is the
 * only code that visits the mailbox, so nothing here fetches.
 */
class ChatRefresh(
    private val storage: ChatStorage,
    private val received: ReceivedItems,
    private val ownKey: String
) {
    private val lock = Mutex()

    suspend fun apply(items: List<ChatItem>) = lock.withLock {
        received.apply(items)
        tidy()
    }

    /** Names new chats, joins double ones and deletes messages whose disappear time has passed. */
    suspend fun visit() = lock.withLock { tidy() }

    private suspend fun tidy() {
        received.nameNewChats()
        joinDoubleChats()
        storage.messages.deleteExpired(System.currentTimeMillis())
        storage.votes.deleteOrphanReactions()
    }

    // Two phones can still start a chat with each other at the same moment. What either chat
    // holds is shown in the one used last, and the other one, then empty, is not listed.
    private suspend fun joinDoubleChats() {
        for (person in storage.members.peopleWithSeveralChats(ownKey)) {
            val main = storage.members.personChatWith(person) ?: continue
            for (other in storage.members.chatsToJoin(main, person)) storage.join(other, main)
        }
    }
}
