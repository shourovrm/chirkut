package app.chirkut.community

import app.chirkut.ChirkutApplication
import app.chirkut.messaging.ChatItem
import app.chirkut.messaging.MessagingStore
import app.chirkut.storage.CommunityRecord
import app.chirkut.storage.MemberRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * The community this phone belongs to: starting or joining one, its members, and the loop
 * that fetches messages while the app is on screen. ChirkutApplication keeps one.
 */
class CommunityService(app: ChirkutApplication, store: MessagingStore) {
    private val context = CommunityContext(app, store)
    private val activator = CommunityActivator(context)
    private val members = CommunityMembers(context)

    /** Sends this member's saved profile and photo to the community. */
    val profile = ProfilePublisher(context)

    private val loop = CommunityLoop(context, activator, members, profile)
    private val starter = CommunityStarter(context)

    // Changes made from a button must finish even when the screen that asked has gone.
    private val actions = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val failed = MutableSharedFlow<Problem>(extraBufferCapacity = 1)

    /** The community, or null when this phone is in none. Waiting until an admin lets it in. */
    val community: StateFlow<CommunityRecord?> = context.state

    val memberRecords: Flow<List<MemberRecord>> by lazy { context.members.observe() }

    /** Why a change made from a button did not work. */
    val failures: SharedFlow<Problem> = failed

    /** Receives what each visit to the mailbox read. The main session connects it. */
    var onItems: suspend (List<ChatItem>) -> Unit by loop::onItems

    /** Loads the saved community and its Session, unless that was done already. */
    suspend fun resume() = activator.resume()

    /** Starts a community with the setup link of a server. Throws CommunityException. */
    suspend fun startCommunity(setup: SetupLink?, name: String) {
        starter.start(setup ?: throw CommunityException(Problem.BadLink), name)
        // The first visit publishes this member's token and key packages. If the server
        // cannot be reached now, the loop repeats it.
        loop.visit()
    }

    /** Joins with the text of an invite link. Throws CommunityException with the reason. */
    suspend fun join(link: String) {
        val parsed = try {
            InviteLink.parse(link)
        } catch (bad: IllegalArgumentException) {
            throw CommunityException(Problem.BadLink, bad)
        }
        starter.join(parsed)
    }

    /** A new invite link for the admin to share. */
    suspend fun inviteLink(lifetime: InviteLifetime): String =
        guarded { members.inviteLink(lifetime) }

    /** For when a wake-up arrives while the app is not on screen: the mailbox comes first. */
    suspend fun visitOnce() {
        loop.visit()
        loop.upkeep()
    }

    /** Runs the loop; cancel it when the app is neither on screen nor in a call. */
    suspend fun run() = loop.run()

    fun approve(memberKey: ByteArray) = act { members.approve(memberKey) }

    fun remove(memberKey: ByteArray) = act { members.remove(memberKey) }

    fun setRole(memberKey: ByteArray, role: Role) = act { members.setRole(memberKey, role) }

    fun setBlocked(memberKey: ByteArray, blocked: Boolean) =
        act { members.setBlocked(memberKey, blocked) }

    private fun act(change: suspend () -> Unit) {
        actions.launch {
            try {
                change()
            } catch (refused: ServerException) {
                failed.tryEmit(problemOf(refused))
            }
        }
    }
}
