package app.chirkut.ui.conversation

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import app.chirkut.R
import java.io.File
import kotlinx.coroutines.launch

private const val ANY_FILE = "*/*"

/** The attach sheet and the poll editor, when one is showing. */
@Composable
fun AttachSheets(state: ConversationState) {
    if (state.attaching) AttachSheet(state, rememberPickers(state))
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
    // Saved by path: the activity can be recreated while the camera app is open.
    var capturePath by rememberSaveable { mutableStateOf<String?>(null) }
    val takePicture = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { taken ->
        val file = capturePath?.let(::File) ?: return@rememberLauncherForActivityResult
        if (taken) scope.launch { state.addCapturedPhoto(context, file) } else file.delete()
    }
    val captureVideo = rememberLauncherForActivityResult(
        ActivityResultContracts.CaptureVideo()
    ) { recorded ->
        val file = capturePath?.let(::File) ?: return@rememberLauncherForActivityResult
        if (recorded) scope.launch { state.addCapturedVideo(context, file) } else file.delete()
    }
    // The camera app fails without the permission, so it is asked first and the camera opens after.
    fun withCameraPermission(open: () -> Unit): (Boolean) -> Unit = { granted ->
        if (granted) open() else state.notice = R.string.media_camera_denied
    }
    val openCameraForPhoto = {
        val file = newCaptureFile(context, ".jpg")
        capturePath = file.path
        takePicture.launch(captureUri(context, file))
    }
    val openCameraForVideo = {
        val file = newCaptureFile(context, ".mp4")
        capturePath = file.path
        captureVideo.launch(captureUri(context, file))
    }
    val askCameraForPhoto = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
        withCameraPermission(openCameraForPhoto)
    )
    val askCameraForVideo = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
        withCameraPermission(openCameraForVideo)
    )
    val cameraAllowed = {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
    }
    return AttachPickers(
        onTakePhoto = {
            if (cameraAllowed()) openCameraForPhoto() else askCameraForPhoto.launch(Manifest.permission.CAMERA)
        },
        onRecordVideo = {
            if (cameraAllowed()) openCameraForVideo() else askCameraForVideo.launch(Manifest.permission.CAMERA)
        },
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
    val onTakePhoto: () -> Unit,
    val onRecordVideo: () -> Unit,
    val onPhoto: () -> Unit,
    val onVideo: () -> Unit,
    val onFile: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AttachSheet(state: ConversationState, pickers: AttachPickers) {
    ModalBottomSheet(onDismissRequest = { state.attaching = false }) {
        AttachOption(R.drawable.ic_photo_camera, R.string.media_take_photo) {
            state.attaching = false
            pickers.onTakePhoto()
        }
        AttachOption(R.drawable.ic_videocam, R.string.media_record_video) {
            state.attaching = false
            pickers.onRecordVideo()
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
