package app.chirkut.messaging

import app.chirkut.community.Delivery
import app.chirkut.community.MailboxAddress
import app.chirkut.community.Mailboxes
import app.chirkut.community.WaitingMessage
import app.chirkut.encryption.Identity
import app.chirkut.encryption.OwnKeyPackage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }

/** One server shared by every phone in a test: mailboxes and key packages by member key. */
private class FakeServerState {
    val mailboxes = mutableMapOf<String, MutableList<WaitingMessage>>()
    val keyPackages = mutableMapOf<String, MutableList<ByteArray>>()
    var nextId = 0
    val deliveries = mutableListOf<Delivery>()
}

private class FakeServer(private val state: FakeServerState, private val owner: ByteArray) :
    Mailboxes {
    override suspend fun uploadKeyPackages(keyPackages: List<ByteArray>) {
        state.keyPackages.getOrPut(owner.hex()) { mutableListOf() }.addAll(keyPackages)
    }

    override suspend fun takeKeyPackage(memberKey: ByteArray): ByteArray? =
        state.keyPackages[memberKey.hex()]?.removeFirstOrNull()

    override suspend fun leaveMessage(to: MailboxAddress, message: ByteArray, delivery: Delivery) {
        state.deliveries += delivery
        val id = "m${state.nextId++}"
        val box = state.mailboxes.getOrPut(to.memberKey.hex()) { mutableListOf() }
        box += WaitingMessage(id, message, receivedAt = 0)
    }

    override suspend fun waitingMessages(): List<WaitingMessage> =
        state.mailboxes[owner.hex()].orEmpty().toList()

    override suspend fun acknowledge(messageIds: List<String>) {
        state.mailboxes[owner.hex()]?.removeAll { it.id in messageIds }
    }
}

private class MemoryStore(private val everyone: List<Identity>) : MessagingStore {
    val states = mutableMapOf<String, ByteArray>()
    val members = mutableMapOf<String, List<ByteArray>>()
    val keyPackages = mutableListOf<OwnKeyPackage>()
    val received = mutableListOf<ChatItem>()

    override suspend fun groupState(chatId: String) = states[chatId]

    override suspend fun saveGroupState(chatId: String, state: ByteArray) {
        states[chatId] = state
    }

    override suspend fun chatMembers(chatId: String) = members[chatId].orEmpty()

    override suspend fun saveChatMembers(chatId: String, memberKeys: List<ByteArray>) {
        members[chatId] = memberKeys
    }

    override suspend fun contact(memberKey: ByteArray): Contact? = everyone
        .firstOrNull { it.publicKey.contentEquals(memberKey) }
        ?.let { Contact(it.publicKey, name = "someone", deliveryToken = byteArrayOf(1)) }

    override suspend fun saveOwnKeyPackage(keyPackage: OwnKeyPackage) {
        keyPackages += keyPackage
    }

    override suspend fun ownKeyPackages() = keyPackages.toList()

    override suspend fun deleteOwnKeyPackage(keyPackage: OwnKeyPackage) {
        keyPackages -= keyPackage
    }

    override suspend fun saveReceived(item: ChatItem) {
        received += item
    }
}

private class Phone(val identity: Identity, everyone: List<Identity>, server: FakeServerState) {
    val store = MemoryStore(everyone)
    val messenger = Messenger(identity, FakeServer(server, identity.publicKey), store)
}

class MessengerTest {
    private val hello = "The lift is working".encodeToByteArray()
    private val identities = List(3) { Identity.create() }
    private val server = FakeServerState()
    private val alice = Phone(identities[0], identities, server)
    private val bob = Phone(identities[1], identities, server)
    private val carol = Phone(identities[2], identities, server)

    @Test
    fun aMessageReachesTheOtherPersonWithItsSender() = runBlocking {
        bob.messenger.publishKeyPackages(count = 2)
        alice.messenger.startChat("chat-1", listOf(bob.identity.publicKey))
        alice.messenger.send("chat-1", hello, Delivery.Wake)

        val collected = bob.messenger.collect()

        assertEquals(1, collected.items.size)
        assertTrue(collected.unreadable.isEmpty())
        val item = bob.store.received.single()
        assertArrayEquals(hello, item.content)
        assertArrayEquals(alice.identity.publicKey, item.senderKey)
        assertEquals("chat-1", item.chatId)
    }

    @Test
    fun startingAChatWakesNobodyAndAMessageWakesItsReader() = runBlocking {
        bob.messenger.publishKeyPackages(count = 1)
        alice.messenger.startChat("chat-1", listOf(bob.identity.publicKey))
        alice.messenger.send("chat-1", hello, Delivery.Wake)

        assertEquals(listOf(Delivery.Quiet, Delivery.Wake), server.deliveries)
    }

    @Test
    fun theOtherPersonCanAnswer() = runBlocking {
        bob.messenger.publishKeyPackages(count = 1)
        alice.messenger.startChat("chat-1", listOf(bob.identity.publicKey))
        bob.messenger.collect()

        bob.messenger.send("chat-1", hello, Delivery.Wake)
        alice.messenger.collect()

        assertArrayEquals(hello, alice.store.received.single().content)
    }

    @Test
    fun everyMemberOfAGroupGetsTheMessageAndTheSenderDoesNot() = runBlocking {
        bob.messenger.publishKeyPackages(count = 1)
        carol.messenger.publishKeyPackages(count = 1)
        val others = listOf(bob.identity.publicKey, carol.identity.publicKey)
        alice.messenger.startChat("group-1", others)
        bob.messenger.collect()
        carol.messenger.collect()

        bob.messenger.send("group-1", hello, Delivery.Wake)
        alice.messenger.collect()
        carol.messenger.collect()
        bob.messenger.collect()

        assertArrayEquals(hello, alice.store.received.single().content)
        assertArrayEquals(hello, carol.store.received.single().content)
        assertTrue(bob.store.received.isEmpty())
    }

    @Test
    fun theMailboxIsEmptyAfterCollectingAndAUsedKeyPackageIsGone() = runBlocking {
        bob.messenger.publishKeyPackages(count = 2)
        alice.messenger.startChat("chat-1", listOf(bob.identity.publicKey))
        alice.messenger.send("chat-1", hello, Delivery.Wake)

        bob.messenger.collect()

        assertEquals(0, bob.messenger.collect().items.size)
        assertEquals(1, bob.store.keyPackages.size)
    }

    @Test
    fun bytesThatAreNotAMessageAreReportedAndCleared() = runBlocking {
        FakeServer(server, alice.identity.publicKey)
            .leaveMessage(
                MailboxAddress(bob.identity.publicKey, byteArrayOf(1)),
                byteArrayOf(9, 9, 9),
                Delivery.Wake
            )

        val collected = bob.messenger.collect()

        assertEquals(0, collected.items.size)
        assertEquals(1, collected.unreadable.size)
        assertFalse(bob.messenger.collect().unreadable.isNotEmpty())
    }

    @Test
    fun aPersonAddedLaterReadsWhatIsSentAfterwardsAndSoDoTheOldMembers() = runBlocking {
        bob.messenger.publishKeyPackages(count = 1)
        carol.messenger.publishKeyPackages(count = 1)
        alice.messenger.startChat("chat-1", listOf(bob.identity.publicKey))
        bob.messenger.collect()

        alice.messenger.addMembers("chat-1", listOf(carol.identity.publicKey))
        bob.messenger.collect()
        carol.messenger.collect()
        alice.messenger.send("chat-1", hello, Delivery.Wake)

        assertArrayEquals(hello, bob.messenger.collect().items.single().content)
        assertArrayEquals(hello, carol.messenger.collect().items.single().content)
        assertEquals(3, alice.store.chatMembers("chat-1").size)
        assertEquals(3, carol.store.chatMembers("chat-1").size)
    }
}
