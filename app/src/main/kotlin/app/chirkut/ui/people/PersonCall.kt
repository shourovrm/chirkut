package app.chirkut.ui.people

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.chirkut.ui.call.LocalCallCenter
import app.chirkut.ui.call.rememberCallPermissions

/**
 * Calls the person with this member key, as hex, after asking for the microphone and, for a
 * video call, the camera. The returned function takes whether video is wanted.
 */
@Composable
fun rememberPersonCall(memberKey: String): (Boolean) -> Unit {
    val center = LocalCallCenter.current
    var video by remember { mutableStateOf(false) }
    val ask = rememberCallPermissions { granted ->
        if (granted.microphone) {
            center?.startCall(listOf(memberKey.hexToByteArray()), video && granted.camera)
        }
    }
    return { wantVideo ->
        video = wantVideo
        ask(wantVideo)
    }
}
