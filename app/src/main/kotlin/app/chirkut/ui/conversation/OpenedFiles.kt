package app.chirkut.ui.conversation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import app.chirkut.messaging.SealedFile
import java.io.File

/**
 * The file of a message on this phone: the copy it was sent from, or the received file after
 * it has been fetched and opened once. Null while that is going on, or when it failed.
 */
@Composable
fun rememberOpenedFile(state: ConversationState, local: File?, remote: SealedFile?): File? {
    val link = state.link
    val opened = produceState(local, local, remote) {
        value = when {
            local != null -> local
            remote != null && link != null -> link.open(remote)
            else -> null
        }
    }
    return opened.value
}
