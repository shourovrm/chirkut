package app.chirkut.ui.people

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.Contact
import app.chirkut.sample.Member
import app.chirkut.ui.chats.toMember
import app.chirkut.ui.conversation.colorIndexOf

/**
 * Someone this member knows. [rosterId] is null for a person outside the community, and
 * [contact] for one who can no longer be written to or called.
 */
class KnownPerson(val member: Member, val about: String, val rosterId: Int?, val contact: Contact?)

/**
 * The person with this member key, as hex. [lastName] is what they were called in a chat or a
 * call, for a person who has left.
 */
@Composable
fun rememberKnownPerson(memberKey: String, roster: Roster, lastName: String): KnownPerson {
    val contact by produceState<Contact?>(initialValue = null, memberKey, roster) {
        value = ChatServices.current?.members?.contact(memberKey.hexToByteArray())
    }
    val id = roster.idOf(memberKey)
    if (id == null) {
        val member = contact?.toMember() ?: formerMember(memberKey, lastName)
        return KnownPerson(member, about = "", rosterId = null, contact)
    }
    val reachable = contact.takeIf { id !in roster.blocked }
    return KnownPerson(roster.member(id), roster.about(id), id, reachable)
}

private fun formerMember(memberKey: String, name: String) = Member(
    name = name,
    initials = name.take(1).uppercase(),
    colorIndex = colorIndexOf(memberKey),
    key = memberKey
)
