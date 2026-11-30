package app.chirkut.messaging

import app.chirkut.storage.ChirkutDatabase
import app.chirkut.storage.StoredMessage
import app.chirkut.storage.StoredReaction
import app.chirkut.storage.StoredVote

/** The tables of the chats, held together so the chat classes take one parameter. */
class ChatStorage(database: ChirkutDatabase) {
    val chats = database.chatDao()
    val members = database.chatMemberDao()
    val messages = database.messageDao()
    val votes = database.voteDao()
    val skins = database.chatSkinDao()
}

/** The messages of one chat, oldest first, the votes cast in its polls and the reactions. */
class Conversation(
    val messages: List<StoredMessage>,
    val votes: List<StoredVote>,
    val reactions: List<StoredReaction>
)
