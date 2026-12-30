package app.chirkut.messaging

import androidx.room.withTransaction
import app.chirkut.storage.ChirkutDatabase
import app.chirkut.storage.StoredMessage
import app.chirkut.storage.StoredReaction
import app.chirkut.storage.StoredVote
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** The tables of the chats, held together so the chat classes take one parameter. */
class ChatStorage(private val database: ChirkutDatabase) {
    val chats = database.chatDao()
    val members = database.chatMemberDao()
    val messages = database.messageDao()
    val votes = database.voteDao()
    val skins = database.chatSkinDao()
    val calls = database.callHistory()

    /** Removes a chat and everything in it from this phone. */
    suspend fun forget(chatId: String) = database.withTransaction {
        clear(chatId, personKey = null)
        members.clear(chatId)
        chats.deleteChat(chatId)
    }

    /**
     * Removes what was said in a chat, and the calls with [personKey]. The chat keeps its
     * members and its encrypted state: without them nothing the other phone sends later could
     * be read. A chat with nothing in it is not listed until something arrives.
     */
    suspend fun clear(chatId: String, personKey: String?) = database.withTransaction {
        chats.deleteVotes(chatId)
        chats.deleteMessages(chatId)
        votes.deleteOrphanReactions()
        personKey?.let { chats.deleteCallsWith(it) }
    }

    /**
     * Shows what is in one chat with a person in another chat with them. Each chat keeps its
     * encrypted state, so a message that still comes in the first one can be read.
     */
    suspend fun join(from: String, to: String) {
        // Read before the transaction: a Flow has its own connection and could wait for it.
        val moved = votes.observeReactions(from).first().map {
            StoredReaction(it.messageId, it.memberKey, to, it.emoji, it.at)
        }
        database.withTransaction {
            moved.forEach { votes.save(it) }
            members.moveMessages(from, to)
            votes.moveVotes(from, to)
            // Messages that were read before they moved must not count as unread.
            val lastRead = chats.chat(from)?.settings?.lastReadId
            if (lastRead != null && chats.chat(to)?.settings?.lastReadId == null) {
                chats.setLastRead(to, lastRead)
            }
        }
    }
}

/** The messages of one chat, oldest first, the votes cast in its polls and the reactions. */
class Conversation(
    val messages: List<StoredMessage>,
    val votes: List<StoredVote>,
    val reactions: List<StoredReaction>
)
