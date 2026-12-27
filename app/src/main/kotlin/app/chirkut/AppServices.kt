package app.chirkut

import app.chirkut.call.CallPerson
import app.chirkut.call.CallServices
import app.chirkut.community.CommunityService
import app.chirkut.community.ContactCode
import app.chirkut.community.Session
import app.chirkut.community.Standing
import app.chirkut.community.fromBase64Url
import app.chirkut.community.toBase64Url
import app.chirkut.community.toOutsideContact
import app.chirkut.messaging.ChatItem
import app.chirkut.messaging.CommunityMembers
import app.chirkut.messaging.Contact
import app.chirkut.messaging.TextBody
import app.chirkut.messaging.newId
import app.chirkut.messaging.startPerson
import app.chirkut.messaging.toHex
import app.chirkut.settings.AppSettings
import app.chirkut.storage.CallHistoryDao
import app.chirkut.storage.CommunityContacts
import app.chirkut.storage.CommunityMemberDao
import app.chirkut.storage.outsider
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

    override suspend fun outsiders(): List<Contact> =
        dao.outsiders().filterNot { it.removed }.map { it.toContact() }

    override suspend fun saveOutsider(code: ContactCode) = dao.saveOutsider(code.toOutsideContact())

    override suspend fun removeOutsider(memberKey: ByteArray) {
        dao.outsider(memberKey)?.let { dao.saveOutsider(it.asRemoved()) }
    }
}

/** What the call center asks of the rest of the app, for a call in one community. */
internal class AppCallServices(
    private val app: ChirkutApplication,
    private val community: CommunityService
) : CallServices {
    override val history: CallHistoryDao = community.database.callHistory()

    override fun session(): Session? = community.session

    override suspend fun chatWith(memberKey: ByteArray): String {
        val chats = checkNotNull(community.chats) { "no community session" }
        val contact = checkNotNull(chats.members.contact(memberKey)) { "not a known member" }
        return chats.startPerson(contact)
    }

    override suspend fun hasChatWith(memberKey: ByteArray): Boolean =
        community.chats?.storage?.members?.personChatWith(memberKey.toHex()) != null

    override suspend fun nameOf(memberKey: ByteArray): String =
        community.chats?.members?.contact(memberKey)?.name
            ?: memberKey.toBase64Url().take(SHORT_KEY_LENGTH)

    override suspend fun sendText(memberKey: ByteArray, text: String) {
        val chats = checkNotNull(community.chats) { "no community session" }
        chats.send(chatWith(memberKey), TextBody(newId(), System.currentTimeMillis(), text))
    }

    override fun ownKey(): ByteArray? = community.session?.self?.publicKey

    override suspend fun people(): List<CallPerson> =
        community.chats?.members?.everyone().orEmpty().map { CallPerson(it.key, it.name) }

    override suspend fun settings(): AppSettings = app.settings()

    override fun appOnScreen(): Boolean = app.onScreen.value
}

/** Whether a received item is a step of a call, which goes to the call center. */
internal fun ChatItem.isCallStep(): Boolean = try {
    JSONObject(content.decodeToString()).optString("kind") == "call"
} catch (expectedForOtherContent: JSONException) {
    false
}
