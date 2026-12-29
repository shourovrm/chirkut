package app.chirkut.messaging

import app.chirkut.community.CommunityAddress
import app.chirkut.community.Delivery
import app.chirkut.community.MailboxAddress
import app.chirkut.community.Mailboxes
import app.chirkut.community.ServerException
import app.chirkut.community.WaitingMessage
import app.chirkut.encryption.Identity
import app.chirkut.encryption.OwnKeyPackage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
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
    val lastResorts = mutableMapOf<String, ByteArray>()
    var nextId = 0
    val deliveries = mutableListOf<Delivery>()

    /** The community each request about another person went to; null is the sender's own. */
    val homes = mutableListOf<CommunityAddress?>()

    /** When set, clearing a mailbox fails as it does when the connection is lost. */
    var offlineWhenClearing = false

    /** When set, leaving a message waits for it, as on a slow connection. */
    var slowDelivery: CompletableDeferred<Unit>? = null
}

private class FakeServer(private val state: FakeServerState, private val owner: ByteArray) :
    Mailboxes {
    override suspend fun uploadKeyPackages(keyPackages: List<ByteArray>) {
        state.keyPackages.getOrPut(owner.hex()) { mutableListOf() }.addAll(keyPackages)
    }

    override suspend fun uploadLastResortKeyPackage(keyPackage: ByteArray) {
        state.lastResorts[owner.hex()] = keyPackage
    }

    // As the server does: the last-resort package is handed out without being used up.
    override suspend fun takeKeyPackage(of: MailboxAddress): ByteArray? {
        state.homes += of.home
        val key = of.memberKey.hex()
        return state.keyPackages[key]?.removeFirstOrNull() ?: state.lastResorts[key]
    }

    override suspend fun leaveMessage(to: MailboxAddress, message: ByteArray, delivery: Delivery) {
        state.slowDelivery?.await()
        state.deliveries += delivery
        state.homes += to.home
        val id = "m${state.nextId++}"
        val box = state.mailboxes.getOrPut(to.memberKey.hex()) { mutableListOf() }
        box += WaitingMessage(id, message, receivedAt = 0)
    }

    override suspend fun waitingMessages(): List<WaitingMessage> =
        state.mailboxes[owner.hex()].orEmpty().toList()

    override suspend fun acknowledge(messageIds: List<String>) {
        if (state.offlineWhenClearing) throw ServerException(0, "offline")
        state.mailboxes[owner.hex()]?.removeAll { it.id in messageIds }
    }
}

private class MemoryStore(private val everyone: List<Identity>) : MessagingStore {
    val states = mutableMapOf<String, ByteArray>()
    val members = mutableMapOf<String, List<ByteArray>>()
    val keyPackages = mutableListOf<OwnKeyPackage>()
    val received = mutableListOf<ChatItem>()
    val blocked = mutableListOf<ByteArray>()

    /** People who left the community: no longer contacts. */
    val gone = mutableListOf<ByteArray>()
    var homeOfOthers: CommunityAddress? = null

    override suspend fun groupState(chatId: String) = states[chatId]

    override suspend fun saveGroupState(chatId: String, state: ByteArray) {
        states[chatId] = state
    }

    override suspend fun chatMembers(chatId: String) = members[chatId].orEmpty()

    override suspend fun saveChatMembers(chatId: String, memberKeys: List<ByteArray>) {
        members[chatId] = memberKeys
    }

    override suspend fun contact(memberKey: ByteArray): Contact? = everyone
        .filterNot { person -> gone.any { it.contentEquals(person.publicKey) } }
        .firstOrNull { it.publicKey.contentEquals(memberKey) }
        ?.let { Contact(it.publicKey, "someone", byteArrayOf(1), home = homeOfOthers) }

    override suspend fun saveOwnKeyPackage(keyPackage: OwnKeyPackage) {
        keyPackages += keyPackage
    }

    override suspend fun ownKeyPackages() = keyPackages.toList()

    override suspend fun deleteOwnKeyPackage(keyPackage: OwnKeyPackage) {
        keyPackages -= keyPackage
    }

    override suspend fun saveReceived(item: ChatItem, chatState: ByteArray) {
        states[item.chatId] = chatState
        received += item
    }

    override suspend fun isBlocked(memberKey: ByteArray) =
        blocked.any { it.contentEquals(memberKey) }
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
    fun aLastResortPackageOpensWelcomesFromSeveralChatsAndIsKept() = runBlocking {
        bob.messenger.keyPackages.publishLastResortOnce()
        alice.messenger.startChat("chat-1", listOf(bob.identity.publicKey))
        carol.messenger.startChat("chat-2", listOf(bob.identity.publicKey))
        alice.messenger.send("chat-1", hello, Delivery.Wake)

        val collected = bob.messenger.collect()

        assertTrue(collected.unreadable.isEmpty())
        assertEquals(setOf("chat-1", "chat-2"), bob.store.states.keys)
        assertEquals(1, bob.store.received.size)
        assertEquals(1, bob.store.keyPackages.size)
        assertEquals(0, bob.messenger.keyPackages.oneUseCount())
    }

    @Test
    fun theLastResortPackageIsPublishedOnlyOnce() = runBlocking {
        bob.messenger.keyPackages.publishLastResortOnce()
        val first = server.lastResorts.getValue(bob.identity.publicKey.hex())
        bob.messenger.keyPackages.publishLastResortOnce()

        assertArrayEquals(first, server.lastResorts.getValue(bob.identity.publicKey.hex()))
        assertEquals(1, bob.store.keyPackages.size)
    }

    @Test
    fun aOneUsePackageIsStillUsedUpByTheChatItOpens() = runBlocking {
        bob.messenger.publishKeyPackages(count = 1)
        bob.messenger.keyPackages.publishLastResortOnce()
        alice.messenger.startChat("chat-1", listOf(bob.identity.publicKey))
        bob.messenger.collect()

        assertEquals(1, bob.store.keyPackages.size)
        assertEquals(0, bob.messenger.keyPackages.oneUseCount())
    }

    @Test
    fun startingAChatWakesNobodyAndAMessageWakesItsReader() = runBlocking {
        bob.messenger.publishKeyPackages(count = 1)
        alice.messenger.startChat("chat-1", listOf(bob.identity.publicKey))
        alice.messenger.send("chat-1", hello, Delivery.Wake)

        assertEquals(listOf(Delivery.Quiet, Delivery.Wake), server.deliveries)
    }

    @Test
    fun aPersonInAnotherCommunityIsReachedThere() = runBlocking {
        val home = CommunityAddress("https://other.example.dev", "AAAAAAAAAAAAAAAAAAAAAA")
        bob.messenger.publishKeyPackages(count = 1)
        alice.store.homeOfOthers = home
        alice.messenger.startChat("chat-1", listOf(bob.identity.publicKey))
        alice.messenger.send("chat-1", hello, Delivery.Wake)

        // The key package, the welcome and the message.
        assertEquals(listOf(home, home, home), server.homes)
    }

    @Test
    fun aBlockedPersonsMessageIsDroppedAndTheChatStillWorksAfterwards() = runBlocking {
        bob.messenger.publishKeyPackages(count = 1)
        alice.messenger.startChat("chat-1", listOf(bob.identity.publicKey))
        bob.messenger.collect()

        bob.store.blocked += alice.identity.publicKey
        alice.messenger.send("chat-1", hello, Delivery.Wake)
        assertTrue(bob.messenger.collect().items.isEmpty())
        assertTrue(bob.store.received.isEmpty())

        bob.store.blocked.clear()
        alice.messenger.send("chat-1", hello, Delivery.Wake)
        assertArrayEquals(hello, bob.messenger.collect().items.single().content)
    }

    @Test
    fun aWelcomeCannotTakeOverAChatThatExists() = runBlocking {
        bob.messenger.publishKeyPackages(count = 2)
        alice.messenger.startChat("chat-1", listOf(bob.identity.publicKey))
        bob.messenger.collect()

        carol.messenger.startChat("chat-1", listOf(bob.identity.publicKey))
        assertEquals(1, bob.messenger.collect().unreadable.size)

        alice.messenger.send("chat-1", hello, Delivery.Wake)
        assertArrayEquals(hello, bob.messenger.collect().items.single().content)
    }

    @Test
    fun aPersonTakenOutOfAGroupGetsNothingAfterwardsAndTheOthersGoOn() = runBlocking {
        bob.messenger.publishKeyPackages(count = 1)
        carol.messenger.publishKeyPackages(count = 1)
        val others = listOf(bob.identity.publicKey, carol.identity.publicKey)
        alice.messenger.startChat("group-1", others)
        bob.messenger.collect()
        carol.messenger.collect()

        alice.messenger.removeMembers("group-1", listOf(carol.identity.publicKey))
        bob.messenger.collect()
        bob.messenger.send("group-1", hello, Delivery.Wake)

        assertArrayEquals(hello, alice.messenger.collect().items.single().content)
        assertTrue(carol.messenger.collect().items.isEmpty())
        assertEquals(2, alice.store.chatMembers("group-1").size)
        assertEquals(2, bob.store.chatMembers("group-1").size)
    }

    @Test
    fun aChatMemberWhoIsNoLongerAContactIsSkippedWhenSending() = runBlocking {
        bob.messenger.publishKeyPackages(count = 1)
        carol.messenger.publishKeyPackages(count = 1)
        val others = listOf(bob.identity.publicKey, carol.identity.publicKey)
        alice.messenger.startChat("group-1", others)
        bob.messenger.collect()
        carol.messenger.collect()

        alice.store.gone += carol.identity.publicKey
        alice.messenger.send("group-1", hello, Delivery.Wake)

        assertArrayEquals(hello, bob.messenger.collect().items.single().content)
        assertTrue(carol.messenger.collect().items.isEmpty())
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
    fun aMessageIsKeptWhenClearingTheMailboxFails() = runBlocking {
        bob.messenger.publishKeyPackages(count = 1)
        alice.messenger.startChat("chat-1", listOf(bob.identity.publicKey))
        bob.messenger.collect()
        alice.messenger.send("chat-1", hello, Delivery.Wake)

        server.offlineWhenClearing = true
        assertTrue(runCatching { bob.messenger.collect() }.isFailure)
        server.offlineWhenClearing = false
        bob.messenger.collect()
        alice.messenger.send("chat-1", hello, Delivery.Wake)
        bob.messenger.collect()

        assertEquals(2, bob.store.received.size)
    }

    @Test
    fun aSlowDeliveryDoesNotHoldBackReceiving() = runBlocking {
        bob.messenger.publishKeyPackages(count = 1)
        alice.messenger.startChat("chat-1", listOf(bob.identity.publicKey))
        bob.messenger.collect()
        bob.messenger.send("chat-1", hello, Delivery.Wake)

        val slow = CompletableDeferred<Unit>()
        server.slowDelivery = slow
        val sending = launch { alice.messenger.send("chat-1", hello, Delivery.Wake) }
        yield()
        val collected = withTimeout(5_000) { alice.messenger.collect() }
        slow.complete(Unit)
        sending.join()

        assertArrayEquals(hello, collected.items.single().content)
    }

    @Test
    fun messagesOfOneChatArriveInTheOrderTheyWereSent() = runBlocking {
        bob.messenger.publishKeyPackages(count = 1)
        alice.messenger.startChat("chat-1", listOf(bob.identity.publicKey))
        val texts = List(20) { "message $it" }

        texts.map { text ->
            launch { alice.messenger.send("chat-1", text.encodeToByteArray(), Delivery.Quiet) }
        }.joinAll()

        val items = bob.messenger.collect().items
        assertEquals(texts, items.map { it.content.decodeToString() })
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
    fun aPersonIsAddedAlthoughAnOldMemberLeftTheCommunity() = runBlocking {
        bob.messenger.publishKeyPackages(count = 1)
        carol.messenger.publishKeyPackages(count = 1)
        alice.messenger.startChat("chat-1", listOf(bob.identity.publicKey))

        alice.store.gone += bob.identity.publicKey
        alice.messenger.addMembers("chat-1", listOf(carol.identity.publicKey))
        carol.messenger.collect()
        alice.messenger.send("chat-1", hello, Delivery.Wake)

        assertArrayEquals(hello, carol.messenger.collect().items.single().content)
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
