package app.chirkut.messaging

import app.chirkut.community.Delivery
import app.chirkut.community.MailboxAddress
import app.chirkut.community.Mailboxes
import app.chirkut.encryption.GroupEncryption
import app.chirkut.encryption.Identity
import app.chirkut.encryption.OwnKeyPackage
import app.chirkut.encryption.Received
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** What one visit to the mailbox brought: the items read and the ids that could not be. */
class Collected(val items: List<ChatItem>, val unreadable: List<String>)

/**
 * Sends and receives the encrypted chats of one member in one community. It keeps nothing
 * in memory between calls: every chat's state is loaded from and saved to the store.
 */
class Messenger(
    private val self: Identity,
    private val server: Mailboxes,
    private val store: MessagingStore
) {
    // Each call loads a chat's state, changes it and saves it, so calls must not overlap.
    private val oneAtATime = Mutex()

    /** Publishes fresh one-use key packages, so others can start a chat with this phone. */
    suspend fun publishKeyPackages(count: Int) = oneAtATime.withLock {
        val fresh = List(count) { GroupEncryption.newKeyPackage(self) }
        for (keyPackage in fresh) store.saveOwnKeyPackage(keyPackage)
        server.uploadKeyPackages(fresh.map { it.publicBytes })
    }

    /** Starts a chat with the given members, for two people or many. */
    suspend fun startChat(chatId: String, memberKeys: List<ByteArray>) = oneAtATime.withLock {
        val group = GroupEncryption.create(self)
        val added = group.add(memberKeys, server.takeKeyPackages(memberKeys))
        store.saveGroupState(chatId, group.save())
        store.saveChatMembers(chatId, group.members())
        val welcome = Envelope(EnvelopeKind.Welcome, chatId, added.welcome).encode()
        for (key in memberKeys) leave(key, welcome, Delivery.Quiet)
    }

    /**
     * Adds members to a chat that exists: the commit goes to the members it had and the
     * welcome to the new ones. Throws IllegalStateException when a new member has no key
     * package left.
     */
    suspend fun addMembers(chatId: String, memberKeys: List<ByteArray>) = oneAtATime.withLock {
        val group = open(chatId)
        val oldMembers = group.members().filterNot { it.contentEquals(self.publicKey) }
        val added = group.add(memberKeys, server.takeKeyPackages(memberKeys))
        store.saveGroupState(chatId, group.save())
        store.saveChatMembers(chatId, group.members())
        val commit = Envelope(EnvelopeKind.Chat, chatId, added.commit).encode()
        for (key in oldMembers) leave(key, commit, Delivery.Quiet)
        val welcome = Envelope(EnvelopeKind.Welcome, chatId, added.welcome).encode()
        for (key in memberKeys) leave(key, welcome, Delivery.Quiet)
    }

    suspend fun send(chatId: String, content: ByteArray, delivery: Delivery) = oneAtATime.withLock {
        val group = open(chatId)
        val sealed = Envelope(EnvelopeKind.Chat, chatId, group.encrypt(content)).encode()
        store.saveGroupState(chatId, group.save())
        for (key in store.chatMembers(chatId)) {
            if (!key.contentEquals(self.publicKey)) leave(key, sealed, delivery)
        }
    }

    /** Fetches what waits in the mailbox, stores what can be read and clears the mailbox. */
    suspend fun collect(): Collected = oneAtATime.withLock {
        val waiting = server.waitingMessages()
        val unreadable = mutableListOf<String>()
        val items = mutableListOf<ChatItem>()
        for (message in waiting) {
            val item = runCatching { read(message.message, message.receivedAt) }
            if (item.isFailure) unreadable += message.id
            item.getOrNull()?.let { items += it }
        }
        // An unreadable message would never become readable, so it is cleared too; the
        // caller reports it.
        if (waiting.isNotEmpty()) server.acknowledge(waiting.map { it.id })
        Collected(items, unreadable)
    }

    private suspend fun read(bytes: ByteArray, receivedAt: Long): ChatItem? {
        val envelope = Envelope.decode(bytes)
        if (envelope.kind == EnvelopeKind.Welcome) {
            join(envelope)
            return null
        }
        return readChat(envelope, receivedAt)
    }

    private suspend fun readChat(envelope: Envelope, receivedAt: Long): ChatItem? {
        val group = open(envelope.chatId)
        val received = group.receive(envelope.payload)
        store.saveGroupState(envelope.chatId, group.save())
        val item = (received as? Received.Message)?.let { message ->
            ChatItem(envelope.chatId, message.sender, receivedAt, message.content)
        }
        if (item == null) {
            store.saveChatMembers(envelope.chatId, group.members())
        } else {
            store.saveReceived(item)
        }
        return item
    }

    // A welcome does not say which of this phone's key packages it was made for, so each
    // unused one is tried.
    private suspend fun join(envelope: Envelope) {
        for (keyPackage in store.ownKeyPackages()) {
            val group = joinWith(envelope.payload, keyPackage) ?: continue
            store.saveGroupState(envelope.chatId, group.save())
            store.saveChatMembers(envelope.chatId, group.members())
            store.deleteOwnKeyPackage(keyPackage)
            return
        }
        error("no key package of this phone opens the welcome")
    }

    private fun joinWith(welcome: ByteArray, keyPackage: OwnKeyPackage): GroupEncryption? =
        runCatching { GroupEncryption.join(welcome, keyPackage) }.getOrNull()

    private suspend fun open(chatId: String): GroupEncryption {
        val state = checkNotNull(store.groupState(chatId)) { "no chat with id $chatId" }
        return GroupEncryption.restore(state)
    }

    private suspend fun leave(memberKey: ByteArray, sealed: ByteArray, delivery: Delivery) {
        val contact =
            checkNotNull(store.contact(memberKey)) { "a chat member is not a known contact" }
        server.leaveMessage(MailboxAddress(memberKey, contact.deliveryToken), sealed, delivery)
    }
}

private suspend fun Mailboxes.takeKeyPackages(memberKeys: List<ByteArray>): List<ByteArray> =
    memberKeys.map { key ->
        checkNotNull(takeKeyPackage(key)) { "a member has no key package left" }
    }
