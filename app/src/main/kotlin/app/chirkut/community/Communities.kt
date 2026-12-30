package app.chirkut.community

import app.chirkut.ChirkutApplication
import app.chirkut.encryption.Identity
import app.chirkut.messaging.ChatService
import app.chirkut.messaging.ChatServices
import app.chirkut.storage.CommunityRecord
import app.chirkut.storage.StoredSetting
import app.chirkut.storage.openChirkutDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val SHOWN_COMMUNITY = "shownCommunity"
private val extraDatabase = Regex("""community-(\d+)\.db""")

/** A community of this phone. [chats] is null while an admin has not let the person in. */
class JoinedCommunity(
    val service: CommunityService,
    val record: CommunityRecord,
    val chats: ChatService?
)

/**
 * Every community this phone is in. Each has a database file, a member key and a connection of
 * its own, so nothing of one community can end up in another. The first one uses the app's main
 * database. One community is shown: the screens that open from the tabs are about that one.
 */
class Communities(private val app: ChirkutApplication) {
    private val first = app.serviceOn(app.database)
    private val services = MutableStateFlow(listOf(first))
    private val shownService = MutableStateFlow(first)
    private val changing = Mutex()
    private var resumed = false

    // The choice must be saved even when the screen that made it has gone.
    private val saving = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** One for each database file, also where this phone has not joined or has left. */
    val all: StateFlow<List<CommunityService>> = services

    val shown: StateFlow<CommunityService> = shownService

    /** What the tabs list. */
    val choice = CommunityChoice(app.database.settings())

    @OptIn(ExperimentalCoroutinesApi::class)
    val joined: Flow<List<JoinedCommunity>> = services.flatMapLatest { list ->
        combine(list.map { joinedOn(it) }) { communities -> communities.filterNotNull() }
    }

    /** Loads the saved communities and the one shown last, unless that was done already. */
    suspend fun resume() = changing.withLock {
        if (resumed) return@withLock
        val others = extraNumbers().map { app.serviceOn(openChirkutDatabase(app, fileOf(it))) }
        for (service in others) service.resume()
        services.value += others
        val lastShown = app.database.settings().value(SHOWN_COMMUNITY)
        others.firstOrNull { it.community.value?.id == lastShown }?.let { shownService.value = it }
        first.resume()
        choice.load()
        resumed = true
        sessionChanged()
    }

    /** Runs the loop of every community; cancel it when the app is not in use. */
    suspend fun run() {
        services.collectLatest { list ->
            coroutineScope { for (service in list) launch { service.run() } }
        }
    }

    /** Collects the mailbox of every community once. A wake-up does not say which one it is for. */
    suspend fun visitOnce() = coroutineScope {
        for (service in all.value) launch { service.visitOnce() }
    }

    fun show(service: CommunityService) {
        shownService.value = service
        ChatServices.current = service.chats
        val id = service.community.value?.id ?: return
        saving.launch { app.database.settings().save(StoredSetting(SHOWN_COMMUNITY, id)) }
    }

    /** A community that was left, or still waits, gives way to one that can be used. */
    fun sessionChanged() {
        if (shown.value.chats == null) {
            all.value.firstOrNull { it.chats != null }?.let { shownService.value = it }
        }
        ChatServices.current = shown.value.chats
    }

    /** The community that holds this chat, or null when the chat is no longer on this phone. */
    suspend fun withChat(chatId: String): CommunityService? =
        all.value.firstOrNull { it.chats?.storage?.chats?.chat(chatId) != null }

    /** Starts a community with the setup link of a server and shows it. */
    suspend fun start(setup: SetupLink?, name: String) {
        resume()
        changing.withLock {
            val service = unused()
            service.startCommunity(setup, name)
            show(service)
            // Tabs that list one community turn to the new one; all of them include it anyway.
            if (choice.id.value != null) choice.choose(service.community.value?.id)
        }
    }

    /**
     * Joins with the text of an invite link. A community already in use stays on screen,
     * because the new one has to wait for an admin. Throws CommunityException.
     */
    suspend fun join(link: String) {
        resume()
        changing.withLock {
            val invite = inviteOf(link)
            if (all.value.any { it.community.value?.isKnownAs(invite.community) == true }) {
                throw CommunityException(Problem.AlreadyInCommunity)
            }
            val service = unused()
            service.join(invite)
            if (shown.value.chats == null) show(service)
        }
    }

    /**
     * Chats with the member of a guest link as a guest, and returns the chat's id. The guest
     * is in no community: this phone only keeps a mailbox for the pass. Throws CommunityException.
     */
    suspend fun joinAsGuest(link: GuestLink, name: String): String {
        resume()
        return changing.withLock {
            if (all.value.any { it.community.value?.id == link.member.home.community }) {
                throw CommunityException(Problem.AlreadyInCommunity)
            }
            val service = unused()
            service.joinAsGuest(link, name)
            show(service)
            service.startGuestChat(link)
        }
    }

    // A file that held a community keeps its chats, so it is never used for another one. Key
    // packages are made when a member is let in, so a file without any was never used.
    private suspend fun unused(): CommunityService {
        val free = all.value.firstOrNull {
            it.community.value == null && it.database.messengerDao().keyPackages().isEmpty()
        }
        if (free != null) return free
        val number = (extraNumbers().maxOrNull() ?: 0) + 1
        val opened = app.serviceOn(openChirkutDatabase(app, fileOf(number)))
        services.value += opened
        return opened
    }

    private fun extraNumbers(): List<Int> = app.databaseList()
        .mapNotNull { extraDatabase.matchEntire(it)?.groupValues?.last()?.toInt() }
        .sorted()
}

/** What [Communities.joined] holds at this moment. */
fun Communities.joinedNow(): List<JoinedCommunity> =
    all.value.mapNotNull { joined(it, it.community.value) }

private fun joinedOn(service: CommunityService): Flow<JoinedCommunity?> =
    service.community.map { joined(service, it) }

private fun joined(service: CommunityService, record: CommunityRecord?): JoinedCommunity? =
    record?.let { JoinedCommunity(service, it, service.chats) }

private fun fileOf(number: Int) = "community-$number.db"

/** The name of the community that [link] invites to. Throws CommunityException. */
suspend fun invitedCommunityName(link: String): String {
    val invite = inviteOf(link)
    // Anyone with the address may ask for the name, so a key made for this request will do.
    val server = httpServerApi(invite.origin, invite.community, Identity.create())
    return guarded { server.community().name }
}

private fun inviteOf(link: String): InviteLink = try {
    InviteLink.parse(link)
} catch (bad: IllegalArgumentException) {
    throw CommunityException(Problem.BadLink, bad)
}
