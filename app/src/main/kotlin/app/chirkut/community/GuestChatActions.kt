package app.chirkut.community

import app.chirkut.messaging.startPerson
import app.chirkut.storage.GuestChat

/**
 * A link that lets a person who is in no community chat with this member until the pass runs
 * out. Throws CommunityException.
 */
suspend fun CommunityService.guestLink(lifetime: GuestLifetime): GuestLink {
    val own = ownContactCode() ?: throw CommunityException(Problem.NoCommunity)
    val pass = guarded { checkNotNull(session).server.newGuestPass(lifetime) }
    return GuestLink(pass.pass, own)
}

/** Ends the guest chat with [chat]'s guest: their mailbox is deleted. Throws CommunityException. */
suspend fun CommunityService.endGuestChat(chat: GuestChat) {
    val session = session ?: throw CommunityException(Problem.NoCommunity)
    val guests = GuestChats(database.guestChats(), session.server)
    guarded { guests.end(chat.guestKey.fromBase64Url()) }
}

/**
 * Opens the chat with the member of a guest link, as an outside contact whose mailbox is this
 * phone's own pass, and returns its id. Throws CommunityException.
 */
internal suspend fun CommunityService.startGuestChat(link: GuestLink): String {
    val chats = chats ?: throw CommunityException(Problem.NoCommunity)
    return try {
        guarded { startOutside(chats, link.member) }
    } catch (noKeyPackage: IllegalStateException) {
        throw failedStart(noKeyPackage)
    }
}
