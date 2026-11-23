package app.chirkut.community

import android.util.Log
import app.chirkut.messaging.ChatItem
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.addNewMembersToAnnouncements
import app.chirkut.storage.CommunityRecord
import kotlinx.coroutines.delay

private const val LOG_TAG = "CommunityLoop"
private const val POLL_MILLIS = 5_000L
private const val FORBIDDEN = 403
private const val VISITS_PER_MEMBER_REFRESH = 2
private const val MIN_KEY_PACKAGES = 5
private const val KEY_PACKAGES_TOP_UP = 20

/**
 * What the app does while it is on screen: every 5 seconds it checks for approval, or
 * collects the mailbox and hands what it read to [onItems]. It also keeps key packages in
 * stock and refreshes the member list now and then.
 */
class CommunityLoop(
    private val context: CommunityContext,
    private val activator: CommunityActivator,
    private val members: CommunityMembers,
    private val publisher: ProfilePublisher
) {
    var onItems: (List<ChatItem>) -> Unit = {}

    private var visits = 0

    /** Runs until the caller cancels it, for example when the app leaves the screen. */
    suspend fun run() {
        while (true) {
            visit()
            delay(POLL_MILLIS)
        }
    }

    // A visit that fails because the server is unreachable is tried again at the next one.
    suspend fun visit() {
        val record = context.state.value ?: return
        try {
            if (record.standingOf() == Standing.Waiting) waitForApproval(record) else work()
        } catch (refused: ServerException) {
            Log.w(LOG_TAG, "A visit to the community failed with status ${refused.status}", refused)
            val wasMember = record.standingOf() != Standing.Waiting
            if (refused.status == FORBIDDEN && wasMember) members.leave()
        }
    }

    private suspend fun waitForApproval(record: CommunityRecord) {
        val listed = activator.checkApproval(record) ?: return
        members.store(listed)
    }

    private suspend fun work() {
        val session = context.app.session ?: return
        val collected = session.messenger.collect()
        if (collected.unreadable.isNotEmpty()) {
            Log.w(LOG_TAG, "${collected.unreadable.size} messages could not be read")
        }
        if (collected.items.isNotEmpty()) onItems(collected.items)
        if (context.store.ownKeyPackages().size < MIN_KEY_PACKAGES) {
            session.messenger.publishKeyPackages(KEY_PACKAGES_TOP_UP)
        }
        // Checked once per run of the app, so the photo is on the server again before it expires.
        if (visits == 0) publisher.publishWhenDue()
        if (visits++ % VISITS_PER_MEMBER_REFRESH == 0) {
            members.refresh()
            ChatServices.current?.addNewMembersToAnnouncements()
        }
    }
}
