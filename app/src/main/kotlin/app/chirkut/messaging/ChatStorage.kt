package app.chirkut.messaging

import app.chirkut.storage.ChatDao
import app.chirkut.storage.ChatMemberDao
import app.chirkut.storage.KeyPackageDao
import app.chirkut.storage.MessageDao
import app.chirkut.storage.StoredMessage
import app.chirkut.storage.StoredVote
import app.chirkut.storage.VoteDao

/** The tables of the chats, held together so the chat classes take one parameter. */
class ChatStorage(
    val chats: ChatDao,
    val members: ChatMemberDao,
    val messages: MessageDao,
    val votes: VoteDao,
    val keyPackages: KeyPackageDao
)

/** The messages of one chat, oldest first, and the votes cast in its polls. */
class Conversation(val messages: List<StoredMessage>, val votes: List<StoredVote>)
