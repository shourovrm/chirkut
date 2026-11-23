package app.chirkut.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.unit.Dp
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.SealedFile

/**
 * The photo of the member with [memberKey] when they have one, otherwise [initials]. Used
 * where a screen knows the person by key only, such as calls.
 */
@Composable
fun PersonAvatar(memberKey: ByteArray, size: Dp, initials: @Composable () -> Unit) {
    val sealed by produceState<SealedFile?>(initialValue = null, memberKey) {
        if (memberKey.isNotEmpty()) value = ChatServices.current?.members?.contact(memberKey)?.photo
    }
    val photo = rememberPhoto(sealed)
    if (photo == null) initials() else AvatarPhoto(photo, size)
}
