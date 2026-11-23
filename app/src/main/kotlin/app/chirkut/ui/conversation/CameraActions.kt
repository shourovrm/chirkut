package app.chirkut.ui.conversation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import app.chirkut.R
import java.io.File
import kotlinx.coroutines.launch

/** What the camera app is opened for. */
private enum class Capture(val extension: String) { Photo(".jpg"), Video(".mp4") }

/** The two camera options of the attach sheet. */
class CameraActions(val onTakePhoto: () -> Unit, val onRecordVideo: () -> Unit)

/** Opens the phone's camera app, after asking for the camera permission when needed. */
@Composable
fun rememberCamera(state: ConversationState): CameraActions {
    val context = LocalContext.current
    var wanted by rememberSaveable { mutableStateOf(Capture.Photo) }
    val open = rememberCameraOpener(state)
    // The camera app refuses an app that declares the permission without holding it.
    val askPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) open(wanted) else state.notice = R.string.media_camera_denied
    }
    val start = { capture: Capture ->
        wanted = capture
        val allowed = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (allowed) open(capture) else askPermission.launch(Manifest.permission.CAMERA)
    }
    return CameraActions(
        onTakePhoto = { start(Capture.Photo) },
        onRecordVideo = { start(Capture.Video) }
    )
}

// A taken photo goes to the composer like a picked one; a recorded video is sent like a
// picked one. The camera's own file is removed after.
@Composable
private fun rememberCameraOpener(state: ConversationState): (Capture) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Saved: the activity can be recreated while the camera app is open.
    var capturePath by rememberSaveable { mutableStateOf<String?>(null) }
    var capturing by rememberSaveable { mutableStateOf(Capture.Photo) }
    val onCaptured: (Boolean) -> Unit = { done ->
        val file = capturePath?.let(::File)
        if (file != null && done) {
            scope.launch { state.addCapture(context, file, capturing) }
        } else {
            file?.delete()
        }
    }
    val takePicture =
        rememberLauncherForActivityResult(ActivityResultContracts.TakePicture(), onCaptured)
    val captureVideo =
        rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo(), onCaptured)
    return { capture ->
        val file = newCaptureFile(context, capture.extension)
        capturePath = file.path
        capturing = capture
        val uri = captureUri(context, file)
        if (capture == Capture.Photo) takePicture.launch(uri) else captureVideo.launch(uri)
    }
}

// An empty file in the cache for the camera app to write into.
private fun newCaptureFile(context: Context, extension: String): File {
    val folder = File(context.cacheDir, "captures").apply { mkdirs() }
    return File.createTempFile("capture", extension, folder)
}

// The authority is the one the manifest gives the FileProvider: the application id and ".files".
private fun captureUri(context: Context, capture: File): Uri =
    FileProvider.getUriForFile(context, context.packageName + ".files", capture)

private suspend fun ConversationState.addCapture(context: Context, file: File, capture: Capture) {
    try {
        val uri = captureUri(context, file)
        if (capture == Capture.Photo) addPhoto(context, uri) else addVideo(context, uri)
    } finally {
        file.delete()
    }
}
