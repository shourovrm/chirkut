package app.chirkut.community

import app.chirkut.messaging.ContactBody
import app.chirkut.messaging.encodeContent
import app.chirkut.messaging.hexToBytes
import app.chirkut.messaging.newId
import app.chirkut.messaging.toHex
import app.chirkut.storage.ChatKind
import app.chirkut.storage.CommunityRecord
import app.chirkut.storage.MemberRecord
import kotlinx.coroutines.flow.first

/**
 * What this phone does when people left the community: it takes them out of the chats it
 * shares with them, and changes its own delivery token, which they knew from its profile.
 * Without the token they can no longer leave messages for this member or wake their phone.
 */
class Departures(private val context: CommunityContext, private val profile: ProfilePublisher) {
    suspend fun follow(departed: List<String>) {
        val session = context.session
        if (departed.isEmpty() || session == null) return
        takeOutOfChats(session, departed.map { it.fromBase64Url().toHex() })
        changeDeliveryToken(session)
    }

    // One member of each chat sends the commit, the same one on every phone, so that two
    // phones never take the same people out at once.
    private suspend fun takeOutOfChats(session: Session, departed: List<String>) {
        val chats = context.chats ?: return
        val own = session.self.publicKey.toHex()
        // A person chat with someone who left needs nothing: they cannot be written to.
        val groups = chats.storage.chats.observeList(own).first()
            .filter { it.kind != ChatKind.Person }
        for (chat in groups) {
            val members = chats.storage.members.keys(chat.id)
            val gone = members.filter { it in departed }
            val staying = members - gone.toSet()
            if (gone.isEmpty() || staying.size < 2 || !takesOut(own, staying)) continue
            session.messenger.removeMembers(chat.id, gone.map { it.hexToBytes() })
        }
    }

    // The server learns the new token's hash first, so the old token stops working at once.
    private suspend fun changeDeliveryToken(session: Session) {
        val token = newSecret()
        session.server.updateOwnRecord(OwnRecord(deliveryTokenHash = sha256(token)))
        val record = context.remember(current().withDeliveryToken(token))
        profile.publish()
        tellOutsideContacts(session, record)
    }

    // People of other communities hold the old token in this member's contact code.
    private suspend fun tellOutsideContacts(session: Session, record: CommunityRecord) {
        val chats = context.chats ?: return
        val home = CommunityAddress(record.serverAddress, record.id)
        val token = record.keys.deliveryToken
        val code = ContactCode(profile.ownName(), home, session.self.publicKey, token)
        val content = ContactBody(newId(), System.currentTimeMillis(), code.text())
        for (outsider in chats.members.outsiders()) {
            val chatId = chats.storage.members.personChatWith(outsider.key.toHex()) ?: continue
            session.messenger.send(chatId, encodeContent(content), Delivery.Quiet)
        }
    }

    private fun current() = checkNotNull(context.state.value) { "this phone is in no community" }
}

/** The let-in members of [previous] who are no longer listed, by member key, without [ownKey]. */
internal fun departedMembers(
    previous: List<MemberRecord>,
    fresh: List<MemberRecord>,
    ownKey: String
): List<String> {
    val listed = fresh.map { it.memberKey }.toSet() + ownKey
    return previous
        .filter { it.roleOf() != Standing.Waiting && it.memberKey !in listed }
        .map { it.memberKey }
}

/** True when this member, of those [staying] in a chat, is the one to take the others out. */
internal fun takesOut(own: String, staying: List<String>): Boolean = staying.min() == own
