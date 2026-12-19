package app.chirkut.community

import app.chirkut.messaging.ChatService
import app.chirkut.messaging.ContactBody
import app.chirkut.messaging.encodeContent
import app.chirkut.messaging.newId
import app.chirkut.messaging.startPerson
import app.chirkut.storage.OutsideContact
import kotlinx.coroutines.CancellationException

/** The contact of a person in another community, as their code describes them. */
fun ContactCode.toOutsideContact() = OutsideContact(key.toBase64Url(), name, token, home)

/** This member's own contact code in the community. Null until they have been let in. */
suspend fun CommunityService.ownContactCode(): ContactCode? {
    val record = community.value?.takeIf { it.standingOf() != Standing.Waiting } ?: return null
    val home = CommunityAddress(record.serverAddress, record.id)
    return ContactCode(profile.ownName(), home, record.keys.publicKey, record.keys.deliveryToken)
}

/**
 * Opens the chat with the person of [code] and returns its id. Someone in a community of this
 * phone is written to there. Anyone else is written to from the community that is shown, and
 * is sent this member's own code, so that they can answer. Throws CommunityException.
 */
suspend fun Communities.startChatWith(code: ContactCode): String {
    all.value.firstOrNull { it.chats != null && it.isHomeOf(code) }?.let { show(it) }
    return try {
        guarded { shown.value.startChatWith(code) }
    } catch (noKeyPackage: IllegalStateException) {
        throw failedStart(noKeyPackage)
    }
}

// A cancellation is an IllegalStateException too; it is not a failed start.
internal fun failedStart(cause: IllegalStateException): Exception =
    cause as? CancellationException ?: CommunityException(Problem.Failed, cause)

private suspend fun CommunityService.startChatWith(code: ContactCode): String {
    val chats = chats ?: throw CommunityException(Problem.NoCommunity)
    if (chats.session.self.publicKey.contentEquals(code.key)) {
        throw CommunityException(Problem.OwnCode)
    }
    return if (isHomeOf(code)) chats.startMember(code) else startOutside(chats, code)
}

// The id is enough: one community can be reached at several addresses.
private fun CommunityService.isHomeOf(code: ContactCode): Boolean =
    community.value?.id == code.home.community

private suspend fun ChatService.startMember(code: ContactCode): String {
    val member = members.contact(code.key) ?: throw CommunityException(Problem.BadLink)
    return startPerson(member)
}

internal suspend fun CommunityService.startOutside(chats: ChatService, code: ContactCode): String {
    val ownCode = checkNotNull(ownContactCode()) { "no community session" }
    chats.members.saveOutsider(code)
    val contact = checkNotNull(chats.members.contact(code.key)) { "the contact was not saved" }
    val chatId = chats.startPerson(contact)
    // Sent straight to the Messenger, which throws when it fails: without it they cannot answer.
    val contactBody = ContactBody(newId(), System.currentTimeMillis(), ownCode.text())
    chats.session.messenger.send(chatId, encodeContent(contactBody), Delivery.Quiet)
    return chatId
}
