package app.chirkut

import android.app.Application
import app.chirkut.call.CallCenter
import app.chirkut.call.TestReportSender
import app.chirkut.community.Communities
import app.chirkut.community.CommunityService
import app.chirkut.community.MailboxCheck
import app.chirkut.community.Session
import app.chirkut.community.StandbyConnection
import app.chirkut.community.StandbyService
import app.chirkut.community.fetchPushAddress
import app.chirkut.community.isBatteryUnrestricted
import app.chirkut.community.observeMuted
import app.chirkut.community.publishPushAddress
import app.chirkut.media.removeMediaOlderThan
import app.chirkut.messaging.CHAT_FILES
import app.chirkut.messaging.ChatItem
import app.chirkut.messaging.MessageNotifier
import app.chirkut.messaging.sendReceivedMarks
import app.chirkut.settings.AppSettings
import app.chirkut.settings.SettingsRepository
import app.chirkut.storage.ChirkutDatabase
import app.chirkut.storage.MAIN_DATABASE
import app.chirkut.storage.openChirkutDatabase
import app.chirkut.update.AppUpdates
import java.io.File
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** How the app is connected: fully while in use, by a quiet line in "Stay connected", or not. */
private enum class Connection { Full, Quiet, None }

class ChirkutApplication : Application() {
    private val background = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Opened on first use by whichever part needs it first.
    val database: ChirkutDatabase by lazy { openChirkutDatabase(this, MAIN_DATABASE) }

    override fun onCreate() {
        super.onCreate()
        MailboxCheck.schedule(this)
        background.launch { removeOldMedia() }
        background.launch { runCommunityWhenNeeded() }
        background.launch { keepRunningWhenAsked() }
    }

    val communities: Communities by lazy { Communities(this) }

    /** The service of the community whose record and chats are in [file]. */
    internal fun serviceOn(file: ChirkutDatabase): CommunityService {
        val service = CommunityService(this, file)
        service.onItems = { items -> deliver(service, items) }
        return service
    }

    /** True while MainActivity is on screen; a message that arrives then needs no notification. */
    val onScreen = MutableStateFlow(false)

    val callCenter: CallCenter by lazy {
        val reports = TestReportSender({ settings() }, appVersion())
        CallCenter(this, { AppCallServices(this, communities.shown.value) }) { report ->
            background.launch { reports.send(report) }
        }
    }

    val updates: AppUpdates by lazy {
        AppUpdates(this, appVersion(), inCall = { callCenter.current.value != null })
    }

    // On screen, and through a whole call even when the app has left the screen: its steps
    // must arrive at once.
    private suspend fun runCommunityWhenNeeded() {
        communities.resume()
        combine(onScreen, callCenter.current, staysConnected()) { shown, call, stays ->
            when {
                shown || call != null -> Connection.Full
                stays -> Connection.Quiet
                else -> Connection.None
            }
        }.distinctUntilChanged().collectLatest { connection ->
            when (connection) {
                Connection.Full -> communities.run()
                Connection.Quiet -> StandbyConnection(this, communities).run()
                Connection.None -> Unit
            }
        }
    }

    // The service stays while the app is on screen too, because Android may refuse to start it
    // once the app has left the screen.
    private suspend fun keepRunningWhenAsked() = staysConnected().collect { stays ->
        if (stays) StandbyService.start(this) else StandbyService.stop(this)
    }

    // The battery permission is given outside the app and nothing tells of it, so it is read
    // again each time the app comes on screen or leaves it.
    private fun staysConnected(): Flow<Boolean> {
        val asked = SettingsRepository(database.settings()).settings.map { it.stayConnected }
        return combine(asked, onScreen) { stays, _ -> stays && isBatteryUnrestricted(this) }
            .distinctUntilChanged()
    }

    // Runs at each session start; the server keeps the latest address.
    internal fun publishOwnPushAddress(session: Session) = fetchPushAddress { address ->
        background.launch { publishPushAddress(session, address) }
    }

    private fun appVersion(): String =
        packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()

    internal suspend fun settings(): AppSettings =
        SettingsRepository(database.settings()).settings.first()

    // A copy that is removed downloads again when its message is opened, so nothing is lost.
    private suspend fun removeOldMedia() {
        val days = settings().removeMediaAfter.days ?: return
        removeMediaOlderThan(File(filesDir, CHAT_FILES), days)
    }

    private suspend fun notifyMessages(from: CommunityService, items: List<ChatItem>) {
        val chats = from.chats ?: return
        if (from.observeMuted().first()) return
        val several = communities.all.value.count { it.chats != null } > 1
        val communityName = if (several) from.community.value?.name else null
        MessageNotifier(this, chats, communityName).notify(items, settings())
    }

    // What the community loop read from the mailbox: call steps ring or steer a call,
    // everything else is stored in its chat.
    private suspend fun deliver(from: CommunityService, items: List<ChatItem>) {
        val services = AppCallServices(this, from)
        for (item in items.filter { it.isCallStep() }) callCenter.onCallContent(item, services)
        val chats = from.chats ?: return
        chats.received(items)
        if (!onScreen.value) notifyMessages(from, items)
        // The marks are sent on their own, so that they do not hold back the next items.
        background.launch { chats.sendReceivedMarks(items) }
    }
}
