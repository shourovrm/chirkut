package app.chirkut.community

import android.util.Log
import app.chirkut.messaging.ChatItem
import app.chirkut.messaging.addNewMembersToAnnouncements
import app.chirkut.messaging.followMemberNames
import app.chirkut.messaging.hexToBytes
import app.chirkut.storage.CommunityRecord
import app.chirkut.storage.StoredItem
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val LOG_TAG = "CommunityLoop"

// How often the mailbox is checked when the live connection says nothing.
private const val POLL_MILLIS = 5_000L
private const val RECONNECT_MILLIS = 3_000L
private const val UPKEEP_MILLIS = 10_000L
private const val FORBIDDEN = 403
private const val SERVER_ERROR = 500
private const val MIN_KEY_PACKAGES = 5
private const val KEY_PACKAGES_TOP_UP = 20

/**
 * What the app does while it is on screen or in a call: it checks for approval, or collects
 * the mailbox when the live connection says so and every 5 seconds, and hands what it read
 * to [onItems]. Beside that it keeps key packages in stock and the member list fresh.
 */
class CommunityLoop(
    private val context: CommunityContext,
    private val activator: CommunityActivator,
    private val members: CommunityMembers,
    private val publisher: ProfilePublisher,
    private val homes: HomeSwitch
) {
    var onItems: suspend (List<ChatItem>) -> Unit = {}

    private val registration = HomeRegistration(context, publisher)

    // A wake-up may visit while the loop does, and each item must be handled once.
    private val visiting = Mutex()
    private val news = Channel<Unit>(Channel.CONFLATED)
    private var published = false

    /** Runs until the caller cancels it. */
    suspend fun run() = coroutineScope {
        launch { stayConnected() }
        // Apart from the visits, so that a slow request here does not hold back a call.
        launch {
            while (true) {
                upkeep()
                delay(UPKEEP_MILLIS)
            }
        }
        while (true) {
            visit()
            withTimeoutOrNull(POLL_MILLIS) { news.receive() }
        }
    }

    private suspend fun stayConnected() {
        // A guest has no live connection; the visits every few seconds are enough.
        if (context.state.value?.standingOf() == Standing.Guest) return
        while (true) {
            if (context.state.value?.home?.gone != true) {
                context.session?.live?.listen { news.trySend(Unit) }
            }
            delay(RECONNECT_MILLIS)
        }
    }

    /** One visit to the mailbox, or one question whether an admin has let this member in. */
    suspend fun visit() = visiting.withLock {
        activator.followHome()
        attempt { record ->
            if (record.standingOf() == Standing.Waiting) waitForApproval(record) else collect()
        }
    }

    /** Keeps key packages, the own photo and the member list up to date. */
    suspend fun upkeep() = attempt { record ->
        if (record.standingOf().isMember()) refresh()
    }

    // What fails because the server is unreachable is tried again the next time.
    private suspend fun attempt(work: suspend (CommunityRecord) -> Unit) {
        // Nothing is left to ask about a community that was deleted.
        val record = context.state.value?.takeUnless { it.home.gone } ?: return
        try {
            work(record)
            homes.reachable()
        } catch (refused: ServerException) {
            if (refused.status == NOT_REACHED || refused.status >= SERVER_ERROR) homes.unreachable()
            Log.w(LOG_TAG, "A request to the community failed: ${refused.status}", refused)
            if (refused.status == FORBIDDEN && canBeRemoved(record)) {
                Log.w(LOG_TAG, "Forgetting the community: this member was removed")
                Leaving(context).forget()
            }
        }
    }

    // The home is read as it is now: the failed work may have moved the phone to another.
    private fun canBeRemoved(before: CommunityRecord): Boolean {
        val home = context.state.value?.home ?: before.home
        return before.standingOf() != Standing.Waiting && knowsItsMembers(home)
    }

    private suspend fun waitForApproval(record: CommunityRecord) {
        activator.checkApproval(record) ?: return
        // Refreshing, not storing what the check read: a new community's first record is made here.
        members.refresh()
    }

    // What was read is handed over even when the visit fails or is stopped halfway, and so is
    // what an earlier run of the app could not hand over.
    private suspend fun collect() {
        val session = context.session ?: return
        try {
            val unreadable = session.messenger.collect().unreadable
            if (unreadable.isNotEmpty()) {
                Log.w(LOG_TAG, "${unreadable.size} messages could not be read")
            }
        } finally {
            withContext(NonCancellable) { handOver() }
        }
    }

    // An item leaves the inbox after it was handled, so it survives the app being stopped. It
    // also leaves when handling it fails, or it would fail again at every start.
    private suspend fun handOver() {
        val inbox = context.database.messengerDao()
        val waiting = inbox.inbox()
        if (waiting.isEmpty()) return
        try {
            onItems(waiting.map(::chatItem))
        } finally {
            inbox.deleteItems(waiting.map { it.id })
        }
    }

    private suspend fun refresh() {
        val session = context.session ?: return
        // First, because only this request tells that the community was deleted.
        val list = members.refresh()
        registration.follow()
        if (session.messenger.keyPackages.oneUseCount() < MIN_KEY_PACKAGES) {
            session.messenger.publishKeyPackages(KEY_PACKAGES_TOP_UP)
        }
        // Checked once per run of the app, so the photo is on the server again before it expires.
        if (!published) publisher.publishWhenDue()
        published = true
        context.chats?.followMemberNames()
        context.chats?.addNewMembersToAnnouncements()
        // Last, because a server from before these features refuses them.
        members.keepAdminRecords(list)
        GuestChats(context.members, session.server).refresh()
        session.messenger.keyPackages.publishLastResortOnce()
    }
}

private fun chatItem(stored: StoredItem) =
    ChatItem(stored.chatId, stored.senderKey.hexToBytes(), stored.receivedAt, stored.content)
