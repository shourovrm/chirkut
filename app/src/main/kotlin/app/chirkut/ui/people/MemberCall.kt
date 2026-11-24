package app.chirkut.ui.people

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.chirkut.ChirkutApplication
import app.chirkut.community.fromBase64Url
import app.chirkut.ui.call.LocalCallCenter
import app.chirkut.ui.call.rememberCallPermissions
import kotlinx.coroutines.launch

/**
 * Calls a member by id, after asking for the microphone and, for a video call, the camera.
 * The id is the member's place in the stored member list. The returned function takes the
 * id and whether video is wanted. A person with no stored members has no one to call.
 */
@Composable
fun rememberMemberCall(): (memberId: Int, video: Boolean) -> Unit {
    val center = LocalCallCenter.current
    val members = (LocalContext.current.applicationContext as ChirkutApplication)
        .database.communityMembers()
    val scope = rememberCoroutineScope()
    var memberId by remember { mutableStateOf(0) }
    var video by remember { mutableStateOf(false) }
    val ask = rememberCallPermissions { granted ->
        if (center != null && granted.microphone) {
            scope.launch {
                val member = members.all().getOrNull(memberId) ?: return@launch
                center.startCall(listOf(member.memberKey.fromBase64Url()), video && granted.camera)
            }
        }
    }
    return { id, wantVideo ->
        memberId = id
        video = wantVideo
        ask(wantVideo)
    }
}
