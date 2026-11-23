package app.chirkut.ui.chats

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.SealedFile
import app.chirkut.messaging.photoOfPerson
import app.chirkut.sample.ChatSummary
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.components.AvatarPhoto
import app.chirkut.ui.components.rememberPhoto
import app.chirkut.ui.start.rememberMembers

/**
 * The avatar of a chat: the photo of the person it is with, otherwise the initials block.
 * A group, a sample chat (no [chatId]) and a person without a photo show the block. The
 * photo follows the member list, so a changed one shows up.
 */
@Composable
fun ChatAvatar(chat: ChatSummary, chatId: String?) {
    val members by rememberMembers()
    val sealed by produceState<SealedFile?>(initialValue = null, chatId, members) {
        value = chatId?.let { ChatServices.current?.photoOfPerson(it) }
    }
    val photo = rememberPhoto(sealed)
    if (photo == null) {
        Avatar(chat.initials, chat.colorIndex)
    } else {
        AvatarPhoto(photo)
    }
}
