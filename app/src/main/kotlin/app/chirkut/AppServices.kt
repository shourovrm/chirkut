package app.chirkut

import app.chirkut.call.CallPerson
import app.chirkut.call.CallServices
import app.chirkut.community.Session
import app.chirkut.community.Standing
import app.chirkut.community.fromBase64Url
import app.chirkut.community.toBase64Url
import app.chirkut.messaging.ChatItem
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.CommunityMembers
import app.chirkut.messaging.Contact
import app.chirkut.messaging.startPerson
import app.chirkut.messaging.toHex
import app.chirkut.settings.AppSettings
import app.chirkut.settings.SettingsRepository
import app.chirkut.storage.CommunityContacts
import app.chirkut.storage.CommunityMemberDao
import kotlinx.coroutines.flow.first
import org.json.JSONException
import org.json.JSONObject

private const val SHORT_KEY_LENGTH = 6

/** The stored member list, as the chats need it. */
internal class StoredMembers(private val dao: CommunityMemberDao, ownKey: ByteArray) :
    CommunityMembers {
    private val contacts = CommunityContacts(dao)
    private val own = ownKey.toBase64Url()

    override suspend fun everyone(): List<Contact> = dao.all()
        .filter { it.roleOf() != Standing.Waiting && it.memberKey != own }
        .mapNotNull { contacts.contact(it.memberKey.fromBase64Url()) }

    override suspend fun contact(memberKey: ByteArray): Contact? = contacts.contact(memberKey)

    override suspend fun isAdmin(memberKey: ByteArray): Boolean =
        dao.byKey(memberKey.toBase64Url())?.roleOf() == Standing.Admin
}

/** What the call center asks of the rest of the app. */
internal class AppCallServices(private val app: ChirkutApplication) : CallServices {
    override fun session(): Session? = app.session

    override suspend fun chatWith(memberKey: ByteArray): String {
        val chats = checkNotNull(ChatServices.current) { "no community session" }
        val contact = checkNotNull(chats.members.contact(memberKey)) { "not a known member" }
        return chats.startPerson(contact)
    }

    override suspend fun hasChatWith(memberKey: ByteArray): Boolean =
        ChatServices.current?.storage?.members?.personChatWith(memberKey.toHex()) != null

    override suspend fun nameOf(memberKey: ByteArray): String =
        ChatServices.current?.members?.contact(memberKey)?.name
            ?: memberKey.toBase64Url().take(SHORT_KEY_LENGTH)

    override fun ownKey(): ByteArray? = app.session?.self?.publicKey

    override suspend fun people(): List<CallPerson> =
        ChatServices.current?.members?.everyone().orEmpty().map { CallPerson(it.key, it.name) }

    override suspend fun settings(): AppSettings =
        SettingsRepository(app.database.settings()).settings.first()

    override fun appOnScreen(): Boolean = app.onScreen.value
}

/** Whether a received item is a step of a call, which goes to the call center. */
internal fun ChatItem.isCallStep(): Boolean = try {
    JSONObject(content.decodeToString()).optString("kind") == "call"
} catch (expectedForOtherContent: JSONException) {
    false
}
