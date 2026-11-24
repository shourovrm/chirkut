package app.chirkut.ui.conversation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import app.chirkut.messaging.peopleToCall
import app.chirkut.ui.call.LocalCallCenter
import app.chirkut.ui.call.rememberCallPermissions
import kotlinx.coroutines.launch

/**
 * Calls the other person of a one-to-one chat, or everyone else in a group, after asking for
 * the microphone and, for a video call, the camera. The returned function takes whether video
 * is wanted.
 */
@Composable
fun rememberChatCall(link: ChatLink): (Boolean) -> Unit {
    val center = LocalCallCenter.current
    val scope = rememberCoroutineScope()
    var video by remember { mutableStateOf(false) }
    val ask = rememberCallPermissions { granted ->
        if (center != null && granted.microphone) {
            scope.launch {
                val people = link.service.peopleToCall(link.chatId)
                center.startCall(people, video && granted.camera)
            }
        }
    }
    return { wantVideo ->
        video = wantVideo
        ask(wantVideo)
    }
}
