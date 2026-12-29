package app.chirkut.ui.components

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Dp
import app.chirkut.community.ServerException
import app.chirkut.media.FileVault
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.SealedFile
import app.chirkut.sample.Member
import app.chirkut.ui.profile.loadPhoto
import app.chirkut.ui.theme.Sizes
import java.io.IOException
import java.security.GeneralSecurityException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val LOG_TAG = "MemberPhoto"

/**
 * The member's photo when they have one, otherwise the block with their initials. [vault] is
 * that of the member's community: the shown one, unless a list holds several.
 */
@Composable
fun MemberAvatar(
    member: Member,
    size: Dp = Sizes.avatar,
    vault: FileVault? = ChatServices.current?.vault
) {
    val photo = rememberPhoto(member.photo, vault)
    if (photo == null) {
        Avatar(member.initials, member.colorIndex, size)
    } else {
        AvatarPhoto(photo, size)
    }
}

/**
 * The picture of a member's [photo], downloaded the first time through the [vault] of their
 * community and kept on the phone. Null while it loads, when the member has none, or when it
 * cannot be fetched.
 */
@Composable
internal fun rememberPhoto(photo: SealedFile?, vault: FileVault?): ImageBitmap? =
    produceState<ImageBitmap?>(initialValue = null, photo, vault) {
        value = if (photo == null || vault == null) null else openPhoto(photo, vault)
    }.value

private suspend fun openPhoto(photo: SealedFile, vault: FileVault): ImageBitmap? = try {
    val file = vault.open(photo)
    withContext(Dispatchers.IO) { loadPhoto(file)?.asImageBitmap() }
} catch (e: ServerException) {
    notOpened(photo, e)
} catch (e: IOException) {
    notOpened(photo, e)
} catch (e: GeneralSecurityException) {
    notOpened(photo, e)
}

private fun notOpened(photo: SealedFile, cause: Exception): ImageBitmap? {
    Log.w(LOG_TAG, "cannot open photo " + photo.fileId, cause)
    return null
}
