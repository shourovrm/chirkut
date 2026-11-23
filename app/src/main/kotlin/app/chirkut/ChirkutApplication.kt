package app.chirkut

import android.app.Application
import app.chirkut.call.CallCenter
import app.chirkut.call.TestReportSender
import app.chirkut.community.CommunityService
import app.chirkut.community.Session
import app.chirkut.community.fetchPushAddress
import app.chirkut.community.publishPushAddress
import app.chirkut.media.removeMediaOlderThan
import app.chirkut.messaging.CHAT_FILES
import app.chirkut.messaging.ChatItem
import app.chirkut.messaging.ChatService
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.MessageNotifier
import app.chirkut.messaging.chatStorage
import app.chirkut.messaging.chatVault
import app.chirkut.messaging.roomMessagingStore
import app.chirkut.settings.SettingsRepository
import app.chirkut.storage.ChirkutDatabase
import app.chirkut.storage.CommunityContacts
import app.chirkut.storage.openChirkutDatabase
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ChirkutApplication : Application() {
    private val background = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Opened on first use by whichever part needs it first.
    val database: ChirkutDatabase by lazy { openChirkutDatabase(this) }

    override fun onCreate() {
        super.onCreate()
        background.launch { removeOldMedia() }
    }

    /** The member in their community. Null until the person has joined and been let in. */
    @Volatile
    var session: Session? = null
        set(value) {
            field = value
            ChatServices.current = value?.let { chatServiceFor(it) }
            value?.let { publishOwnPushAddress(it) }
        }

    val community: CommunityService by lazy {
        val contacts = CommunityContacts(database.communityMembers())
        val store = database.roomMessagingStore { key -> contacts.contact(key) }
        CommunityService(this, store).also { it.onItems = ::deliver }
    }

    /** True while MainActivity is on screen; a message that arrives then needs no notification. */
    @Volatile
    var onScreen = false

    val callCenter: CallCenter by lazy {
        val reports = TestReportSender({ AppCallServices(this).settings() }, appVersion())
        CallCenter(this, AppCallServices(this), database.callHistory()) { report ->
            background.launch { reports.send(report) }
        }
    }

    // Runs at each session start; the server keeps the latest address.
    private fun publishOwnPushAddress(session: Session) = fetchPushAddress { address ->
        background.launch { publishPushAddress(session, address) }
    }

    private fun appVersion(): String =
        packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()

    // A copy that is removed downloads again when its message is opened, so nothing is lost.
    private suspend fun removeOldMedia() {
        val settings = SettingsRepository(database.settings()).settings.first()
        val days = settings.removeMediaAfter.days ?: return
        removeMediaOlderThan(File(filesDir, CHAT_FILES), days)
    }

    private suspend fun notifyMessages(chats: ChatService, items: List<ChatItem>) {
        val settings = SettingsRepository(database.settings()).settings.first()
        MessageNotifier(this, database.chatDao(), chats.members).notify(items, settings)
    }

    private fun chatServiceFor(session: Session) = ChatService(
        database.chatStorage(),
        session,
        StoredMembers(database.communityMembers(), session.self.publicKey),
        chatVault(filesDir, session)
    )

    // What the community loop read from the mailbox: call steps ring or steer a call,
    // everything else is stored in its chat.
    private fun deliver(items: List<ChatItem>) {
        for (item in items.filter { it.isCallStep() }) {
            callCenter.onCallContent(item.senderKey, item.content)
        }
        background.launch {
            val chats = ChatServices.current ?: return@launch
            chats.received(items)
            if (!onScreen) notifyMessages(chats, items)
        }
    }
}
