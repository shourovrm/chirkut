package app.chirkut.ui.chats

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import app.chirkut.messaging.ChatService
import app.chirkut.messaging.Contact
import app.chirkut.messaging.toHex
import app.chirkut.sample.Member
import app.chirkut.ui.conversation.colorIndexOf

/** Someone to chat with. */
class Person(val member: Member, val contact: Contact?)

/** The community's members, or nobody while there is no ChatService. */
@Composable
fun rememberPeople(service: ChatService?): List<Person> {
    val people = produceState(emptyList<Person>(), service) {
        if (service != null) value = membersOf(service)
    }
    return people.value
}

/** Everyone a chat can be started with, by name: members, and people of other communities. */
@Composable
fun rememberEveryone(service: ChatService?): List<Person> =
    (rememberPeople(service) + rememberOutsiders(service)).sortedBy { it.member.name.lowercase() }

/** The people of other communities this member exchanged contact codes with. */
@Composable
fun rememberOutsiders(service: ChatService?): List<Person> {
    val people = produceState(emptyList<Person>(), service) {
        if (service != null) value = service.members.outsiders().map { person(it, admin = false) }
    }
    return people.value
}

private suspend fun membersOf(service: ChatService): List<Person> =
    service.members.everyone().map { person(it, service.members.isAdmin(it.key)) }

private fun person(contact: Contact, admin: Boolean) = Person(contact.toMember(admin), contact)

internal fun Contact.toMember(admin: Boolean = false) = Member(
    name = name,
    initials = name.take(1).uppercase(),
    colorIndex = colorIndexOf(key.toHex()),
    admin = admin,
    photo = photo,
    key = key.toHex()
)
