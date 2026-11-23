package app.chirkut.ui.conversation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import app.chirkut.R
import java.io.File

/** What the camera makes. */
enum class Capture(val extension: String) { Photo(".jpg"), Video(".mp4") }

/** Opens the in-app camera, after asking for the camera permission when needed. */
@Composable
fun rememberCamera(state: ConversationState): () -> Unit {
    val context = LocalContext.current
    val askPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) state.usingCamera = true else state.notice = R.string.media_camera_denied
    }
    return {
        if (isAllowed(context, Manifest.permission.CAMERA)) {
            state.usingCamera = true
        } else {
            askPermission.launch(Manifest.permission.CAMERA)
        }
    }
}

fun isAllowed(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

/** An empty file in the cache for the camera to write into. */
fun newCaptureFile(context: Context, capture: Capture): File {
    val folder = File(context.cacheDir, "captures").apply { mkdirs() }
    return File.createTempFile("capture", capture.extension, folder)
}

/**
 * A taken photo goes to the composer like a picked one; a recorded video is sent like a
 * picked one. The camera's own file is removed after.
 */
suspend fun ConversationState.addCapture(context: Context, file: File, capture: Capture) {
    try {
        // The authority is the one the manifest gives the FileProvider.
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
        if (capture == Capture.Photo) addPhoto(context, uri) else addVideo(context, uri)
    } finally {
        file.delete()
    }
}
