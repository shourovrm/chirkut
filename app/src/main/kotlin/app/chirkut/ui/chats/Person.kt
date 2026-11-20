package app.chirkut.ui.chats

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import app.chirkut.messaging.ChatService
import app.chirkut.messaging.Contact
import app.chirkut.messaging.toHex
import app.chirkut.sample.Member
import app.chirkut.sample.SampleData
import app.chirkut.ui.conversation.colorIndexOf

/** Someone to chat with. contact is null for the sample members, who cannot be written to. */
class Person(val member: Member, val contact: Contact?)

/** The community's members: the real ones when a ChatService exists, otherwise the samples. */
@Composable
fun rememberPeople(service: ChatService?): List<Person> {
    val people = produceState(samplePeople(), service) {
        if (service != null) value = service.members.everyone().map { person(it) }
    }
    return people.value
}

private fun samplePeople(): List<Person> = SampleData.members.map { Person(it, null) }

private fun person(contact: Contact): Person {
    val member = Member(
        name = contact.name,
        initials = contact.name.take(1).uppercase(),
        colorIndex = colorIndexOf(contact.key.toHex())
    )
    return Person(member, contact)
}
