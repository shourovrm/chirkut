package app.chirkut.ui.chats

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import app.chirkut.community.CommunityService
import app.chirkut.messaging.SealedFile
import app.chirkut.messaging.photoOfPerson
import app.chirkut.sample.ChatSummary
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.components.AvatarPhoto
import app.chirkut.ui.components.rememberPhoto
import app.chirkut.ui.start.rememberCommunityService
import app.chirkut.ui.start.rememberMembers

/**
 * The avatar of a chat: the photo of the person it is with, otherwise the initials block.
 * A group, a sample chat (no [chatId]) and a person without a photo show the block. The
 * photo follows the member list of [service], so a changed one shows up.
 */
@Composable
fun ChatAvatar(
    chat: ChatSummary,
    chatId: String?,
    service: CommunityService = rememberCommunityService()
) {
    val members by rememberMembers(service)
    val sealed by produceState<SealedFile?>(initialValue = null, chatId, members) {
        value = chatId?.let { service.chats?.photoOfPerson(it) }
    }
    val photo = rememberPhoto(sealed, service.chats?.vault)
    if (photo == null) {
        Avatar(chat.initials, chat.colorIndex)
    } else {
        AvatarPhoto(photo)
    }
}
