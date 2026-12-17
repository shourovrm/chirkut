package app.chirkut.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.unit.Dp
import app.chirkut.media.FileVault
import app.chirkut.messaging.ChatService
import app.chirkut.messaging.SealedFile
import app.chirkut.ui.start.rememberCommunities

private class PhotoOfPerson(val photo: SealedFile, val vault: FileVault)

private suspend fun photoIn(chats: ChatService, memberKey: ByteArray): PhotoOfPerson? =
    chats.members.contact(memberKey)?.photo?.let { PhotoOfPerson(it, chats.vault) }

/**
 * The photo of the member with [memberKey] when they have one, otherwise [initials]. Used
 * where a screen knows the person by key only, such as calls. The person can be in any of the
 * communities, because a call can come from one that is not shown.
 */
@Composable
fun PersonAvatar(memberKey: ByteArray, size: Dp, initials: @Composable () -> Unit) {
    val communities = rememberCommunities()
    val found by produceState<PhotoOfPerson?>(initialValue = null, memberKey) {
        val chats = communities.all.value.mapNotNull { it.chats }
        value = chats.firstNotNullOfOrNull { photoIn(it, memberKey) }
    }
    val photo = rememberPhoto(found?.photo, found?.vault)
    if (photo == null) initials() else AvatarPhoto(photo, size)
}
