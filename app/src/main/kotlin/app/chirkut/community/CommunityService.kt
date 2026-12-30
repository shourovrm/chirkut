package app.chirkut.community

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import app.chirkut.ChirkutApplication
import app.chirkut.messaging.ChatItem
import app.chirkut.messaging.ChatService
import app.chirkut.storage.ChirkutDatabase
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
 * One community of this phone: starting or joining it, its members, and the loop that fetches
 * messages while the app is on screen. Communities keeps one for each database file.
 */
class CommunityService private constructor(private val context: CommunityContext) :
    CommunityDeletion by OwnerDeletion(context) {
    constructor(app: ChirkutApplication, database: ChirkutDatabase) :
        this(CommunityContext(app, database))

    val database: ChirkutDatabase get() = context.database

    /** Sends this member's saved profile and photo to the community. */
    val profile = ProfilePublisher(context)

    /** The backup home of the community, and the move to it. */
    val backup = BackupHome(context)
    val homes = HomeSwitch(context)
    private val activator = CommunityActivator(context, homes)

    private val members = CommunityMembers(context, Departures(context, profile), homes, backup)

    /** The invite link an admin shares. */
    val invites = InviteMaker(context, backup)

    private val loop = CommunityLoop(context, activator, members, profile, homes)
    private val starter = CommunityStarter(context)

    // Changes made from a button must finish even when the screen that asked has gone.
    private val actions = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val failed = MutableSharedFlow<Problem>(extraBufferCapacity = 1)

    /** The community, or null when this phone is in none. Waiting until an admin lets it in. */
    val community: StateFlow<CommunityRecord?> = context.state

    /** The member in this community, and their chats. Both are null until they are let in. */
    val session: Session? get() = context.session
    val chats: ChatService? get() = context.chats

    val memberRecords: Flow<List<MemberRecord>> by lazy { context.members.observe() }

    /** Why a change made from a button did not work. */
    val failures: SharedFlow<Problem> = failed

    /** Receives what each visit to the mailbox read. ChirkutApplication connects it. */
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

    /** Asks to join the community of the invite. Throws CommunityException with the reason. */
    suspend fun join(invite: InviteLink) {
        starter.join(invite)
    }

    /** Takes the pass of a guest link, so that this phone can chat with the member who made it. */
    suspend fun joinAsGuest(link: GuestLink, name: String) {
        activator.activate(starter.joinAsGuest(link, name))
    }

    /** Gives the community another name. Throws CommunityException with the reason. */
    suspend fun rename(name: String) = guarded { members.rename(name) }

    /** Leaves the community and removes it from this phone. Throws CommunityException. */
    suspend fun leave() = guarded { Leaving(context).leave() }

    /** For when a wake-up arrives while the app is not on screen: the mailbox comes first. */
    suspend fun visitOnce() {
        loop.visit()
        loop.upkeep()
    }

    /** Collects the mailbox once, or asks once whether an admin has let this member in. */
    suspend fun visit() = loop.visit()

    /** Runs the loop; cancel it when the app is neither on screen nor in a call. */
    suspend fun run() = loop.run()

    /** Makes a change to the members that a button asked for; [failures] reports a refusal. */
    fun changeMembers(change: suspend CommunityMembers.() -> Unit) {
        actions.launch {
            try {
                members.change()
            } catch (refused: ServerException) {
                failed.tryEmit(problemOf(refused))
            }
        }
    }
}
