package app.chirkut.ui.conversation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import kotlinx.coroutines.launch

private const val ANY_FILE = "*/*"

/** The attach sheet and the poll editor, when one is showing. */
@Composable
fun AttachSheets(state: ConversationState) {
    // Registered outside the sheet: the sheet closes before a picker or the camera answers,
    // and an answer for a launcher that has left the screen is lost.
    val pickers = rememberPickers(state)
    val camera = rememberCamera(state)
    if (state.attaching) AttachSheet(state, pickers, camera)
    if (state.writingPoll) {
        PollEditor(
            onSend = {
                state.deliver(OutPoll(it))
                state.writingPoll = false
            },
            onDismiss = { state.writingPoll = false }
        )
    }
}

@Composable
private fun rememberPickers(state: ConversationState): AttachPickers {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pickPhoto = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { scope.launch { state.addPhoto(context, it) } } }
    val pickVideo = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { scope.launch { state.addVideo(context, it) } } }
    val pickFile = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { scope.launch { state.addFile(context, it) } } }
    return AttachPickers(
        onPhoto = {
            pickPhoto.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
        },
        onVideo = {
            pickVideo.launch(PickVisualMediaRequest(PickVisualMedia.VideoOnly))
        },
        onFile = { pickFile.launch(arrayOf(ANY_FILE)) }
    )
}

/** What each option of the attach sheet opens. */
private class AttachPickers(
    val onPhoto: () -> Unit,
    val onVideo: () -> Unit,
    val onFile: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AttachSheet(state: ConversationState, pickers: AttachPickers, camera: CameraActions) {
    ModalBottomSheet(onDismissRequest = { state.attaching = false }) {
        AttachOption(R.drawable.ic_photo_camera, R.string.media_take_photo) {
            state.attaching = false
            camera.onTakePhoto()
        }
        AttachOption(R.drawable.ic_videocam, R.string.media_record_video) {
            state.attaching = false
            camera.onRecordVideo()
        }
        AttachOption(R.drawable.ic_image, R.string.media_photo) {
            state.attaching = false
            pickers.onPhoto()
        }
        AttachOption(R.drawable.ic_video_library, R.string.media_video) {
            state.attaching = false
            pickers.onVideo()
        }
        AttachOption(R.drawable.ic_description, R.string.media_file) {
            state.attaching = false
            pickers.onFile()
        }
        AttachOption(R.drawable.ic_ballot, R.string.media_poll) {
            state.attaching = false
            state.writingPoll = true
        }
    }
}

@Composable
private fun AttachOption(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(label)) },
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { Icon(painterResource(icon), contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}
