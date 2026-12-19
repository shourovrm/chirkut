package app.chirkut.messaging

import app.chirkut.community.Delivery
import app.chirkut.community.MailboxAddress
import app.chirkut.community.Mailboxes
import app.chirkut.community.ServerException
import app.chirkut.encryption.GroupEncryption
import app.chirkut.encryption.Identity
import app.chirkut.encryption.OwnKeyPackage
import app.chirkut.encryption.Received
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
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
    // Changing a chat's state is loading, changing and saving it, which must not overlap.
    // It is never held during a request, so a slow one does not hold back the other chats.
    private val oneAtATime = Mutex()

    private val sending = SendOrder()
    private val collecting = Mutex()

    /** Publishes fresh one-use key packages, so others can start a chat with this phone. */
    suspend fun publishKeyPackages(count: Int) {
        val fresh = List(count) { GroupEncryption.newKeyPackage(self) }
        for (keyPackage in fresh) store.saveOwnKeyPackage(keyPackage)
        server.uploadKeyPackages(fresh.map { it.publicBytes })
    }

    /** How many one-use key packages this phone still holds. */
    suspend fun oneUseKeyPackageCount(): Int =
        store.ownKeyPackages().count { !GroupEncryption.isLastResort(it.publicBytes) }

    /**
     * Publishes the last-resort key package, unless this phone made one before. It is kept
     * for good, so a member whose one-use packages were all taken can still be added to chats.
     */
    suspend fun publishLastResortKeyPackageOnce() {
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

    /** Starts a chat with the given members, for two people or many. */
    suspend fun startChat(chatId: String, memberKeys: List<ByteArray>) = sending.inOrder(chatId) {
        val keyPackages = server.takeKeyPackages(memberKeys.map { store.addressOf(it) })
        val added = oneAtATime.withLock {
            val group = GroupEncryption.create(self)
            group.add(memberKeys, keyPackages).also { store.saveGroup(chatId, group) }
        }
        val welcome = Envelope(EnvelopeKind.Welcome, chatId, added.welcome).encode()
        for (key in memberKeys) leave(key, welcome, Delivery.Quiet)
    }

    /**
     * Adds members to a chat that exists: the commit goes to the members it had and the
     * welcome to the new ones. Throws IllegalStateException when a new member has no key
     * package left.
     */
    suspend fun addMembers(chatId: String, memberKeys: List<ByteArray>) = sending.inOrder(chatId) {
        val keyPackages = server.takeKeyPackages(memberKeys.map { store.addressOf(it) })
        val (oldMembers, added) = oneAtATime.withLock {
            val group = store.open(chatId)
            val before = group.members().filterNot { it.contentEquals(self.publicKey) }
            before to group.add(memberKeys, keyPackages).also { store.saveGroup(chatId, group) }
        }
        val commit = Envelope(EnvelopeKind.Chat, chatId, added.commit).encode()
        for (key in oldMembers) leave(key, commit, Delivery.Quiet)
        val welcome = Envelope(EnvelopeKind.Welcome, chatId, added.welcome).encode()
        for (key in memberKeys) leave(key, welcome, Delivery.Quiet)
    }

    /**
     * Takes people who left the community out of a chat. The commit goes to the members who
     * stay; the people taken out get nothing, and cannot read what is sent afterwards.
     */
    suspend fun removeMembers(chatId: String, memberKeys: List<ByteArray>) =
        sending.inOrder(chatId) {
            val (staying, commit) = oneAtATime.withLock {
                val group = store.open(chatId)
                val commit = group.remove(memberKeys)
                store.saveGroup(chatId, group)
                group.members().filterNot { it.contentEquals(self.publicKey) } to commit
            }
            val sealed = Envelope(EnvelopeKind.Chat, chatId, commit).encode()
            for (key in staying) leave(key, sealed, Delivery.Quiet)
        }

    suspend fun send(chatId: String, content: ByteArray, delivery: Delivery) =
        sending.inOrder(chatId) { sealAndLeave(chatId, content, delivery) }

    private suspend fun sealAndLeave(chatId: String, content: ByteArray, delivery: Delivery) {
        val sealed = oneAtATime.withLock {
            val group = store.open(chatId)
            val encrypted = group.encrypt(content)
            store.saveGroupState(chatId, group.save())
            Envelope(EnvelopeKind.Chat, chatId, encrypted).encode()
        }
        // Someone who left the community stays in the chat until a member takes them out;
        // until then nothing is left for them, as they have no mailbox any more.
        val readers = store.chatMembers(chatId).filter {
            !it.contentEquals(self.publicKey) && store.contact(it) != null
        }
        for (key in readers) leave(key, sealed, delivery)
    }

    /**
     * Fetches what waits in the mailbox, stores what can be read and clears the mailbox. What
     * was read stays in the store's inbox, so it is not lost when clearing fails.
     */
    suspend fun collect(): Collected = collecting.withLock {
        val waiting = server.waitingMessages()
        val unreadable = mutableListOf<String>()
        val items = mutableListOf<ChatItem>()
        for (message in waiting) {
            val item = runCatching {
                oneAtATime.withLock { read(message.message, message.receivedAt) }
            }
            // Being stopped is not a sign that the message is unreadable.
            currentCoroutineContext().ensureActive()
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
        val group = store.open(envelope.chatId)
        val received = group.receive(envelope.payload)
        // A blocked person's messages, calls and reactions are dropped; the chat's state moves on.
        if (received !is Received.Message || store.isBlocked(received.sender)) {
            store.saveGroup(envelope.chatId, group)
            return null
        }
        val item = ChatItem(envelope.chatId, received.sender, receivedAt, received.content)
        store.saveReceived(item, group.save())
        return item
    }

    // A welcome does not say which of this phone's key packages it was made for, so each
    // unused one is tried. Its sender picks the chat id, so it may not replace a chat this phone
    // has: that would hand the chat to whoever sent it.
    private suspend fun join(envelope: Envelope) {
        check(store.groupState(envelope.chatId) == null) { "a welcome to a chat that exists" }
        for (keyPackage in store.ownKeyPackages()) {
            val group = joinWith(envelope.payload, keyPackage) ?: continue
            store.saveGroup(envelope.chatId, group)
            if (!GroupEncryption.isLastResort(keyPackage.publicBytes)) {
                store.deleteOwnKeyPackage(keyPackage)
            }
            return
        }
        error("no key package of this phone opens the welcome")
    }

    private suspend fun leave(memberKey: ByteArray, sealed: ByteArray, delivery: Delivery) =
        server.leaveMessage(store.addressOf(memberKey), sealed, delivery)
}

private suspend fun Mailboxes.takeKeyPackages(people: List<MailboxAddress>): List<ByteArray> =
    people.map { person ->
        checkNotNull(takeKeyPackage(person)) { "a member has no key package left" }
    }

private suspend fun MessagingStore.open(chatId: String): GroupEncryption {
    val state = checkNotNull(groupState(chatId)) { "no chat with id $chatId" }
    return GroupEncryption.restore(state)
}

private suspend fun MessagingStore.addressOf(memberKey: ByteArray): MailboxAddress {
    val contact = checkNotNull(contact(memberKey)) { "a chat member is not a known contact" }
    return MailboxAddress(memberKey, contact.deliveryToken, contact.home)
}

private fun joinWith(welcome: ByteArray, keyPackage: OwnKeyPackage): GroupEncryption? =
    runCatching { GroupEncryption.join(welcome, keyPackage) }.getOrNull()

/** Lets what is sent to one chat arrive in the order it was encrypted. */
private class SendOrder {
    private val chats = ConcurrentHashMap<String, Mutex>()

    suspend fun inOrder(chatId: String, send: suspend () -> Unit) =
        chats.computeIfAbsent(chatId) { Mutex() }.withLock { send() }
}

private suspend fun MessagingStore.saveGroup(chatId: String, group: GroupEncryption) {
    saveGroupState(chatId, group.save())
    saveChatMembers(chatId, group.members())
}
