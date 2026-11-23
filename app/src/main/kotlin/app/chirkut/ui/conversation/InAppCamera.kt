package app.chirkut.ui.conversation

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.chirkut.R
import app.chirkut.media.formatDuration
import app.chirkut.ui.theme.MediaSizes
import app.chirkut.ui.theme.Spacing
import kotlinx.coroutines.delay

private const val SECOND_MILLIS = 1_000L

// The mode not chosen is dimmed.
private const val UNCHOSEN_ALPHA = 0.6f
private const val SCRIM_ALPHA = 0.4f

/** The camera over the whole screen: Photo or Video, the shutter, and the lens switch. */
@Composable
fun InAppCamera(state: ConversationState) {
    val context = LocalContext.current
    val session = remember { CameraSession(context, state) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        session.controller.bindToLifecycle(lifecycleOwner)
        onDispose { session.controller.unbind() }
    }
    Dialog(
        onDismissRequest = session::close,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(
                factory = { PreviewView(it).apply { controller = session.controller } },
                modifier = Modifier.fillMaxSize()
            )
            CameraTopBar(session)
            CameraControls(session, Modifier.align(Alignment.BottomCenter))
        }
    }
}

// Close, the time while recording, and the lens switch, on a dark band so they show on
// any picture.
@Composable
private fun CameraTopBar(session: CameraSession) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = SCRIM_ALPHA))
            .safeDrawingPadding()
            .padding(Spacing.dp8),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CameraIcon(R.drawable.ic_close, R.string.conversation_close, session::close)
        if (session.recording != null) RecordingTime()
        CameraIcon(R.drawable.ic_cameraswitch, R.string.call_switch_camera, session::flip)
    }
}

// The shutter, and the Photo and Video choice under it. The choice is hidden while
// recording but keeps its room, so the shutter never moves under the finger.
@Composable
private fun CameraControls(session: CameraSession, modifier: Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().safeDrawingPadding().padding(Spacing.dp16),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        Shutter(session)
        val shown = if (session.recording == null) 1f else 0f
        Box(Modifier.alpha(shown)) { ModeChoice(session) }
    }
}

@Composable
private fun RecordingTime() {
    var seconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(SECOND_MILLIS)
            seconds++
        }
    }
    Text(formatDuration(seconds), color = Color.White, style = MaterialTheme.typography.titleMedium)
}

// White for a photo, red for a video, a red square while recording.
@Composable
private fun Shutter(session: CameraSession) {
    val fill = if (session.mode == Capture.Photo) Color.White else MaterialTheme.colorScheme.error
    val label = if (session.mode ==
        Capture.Photo
    ) {
        R.string.media_take_photo
    } else {
        R.string.media_record_video
    }
    IconButton(
        onClick = session::shutter,
        modifier = Modifier
            .size(MediaSizes.shutter)
            .border(Spacing.dp4, Color.White, CircleShape)
            .padding(Spacing.dp8)
            .background(
                fill,
                if (session.recording !=
                    null
                ) {
                    MaterialTheme.shapes.small
                } else {
                    CircleShape
                }
            )
    ) {
        Text(stringResource(label), color = Color.Transparent)
    }
}

// Asking for the microphone when Video is chosen; without it the video has no sound.
@Composable
private fun ModeChoice(session: CameraSession) {
    val context = LocalContext.current
    val askMicrophone = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { session.switchTo(Capture.Video) }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.dp16)) {
        ModeButton(R.string.media_photo, session.mode == Capture.Photo) {
            session.switchTo(Capture.Photo)
        }
        ModeButton(R.string.media_video, session.mode == Capture.Video) {
            if (isAllowed(context, Manifest.permission.RECORD_AUDIO)) {
                session.switchTo(Capture.Video)
            } else {
                askMicrophone.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }
}

@Composable
private fun ModeButton(@StringRes label: Int, chosen: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(
            text = stringResource(label),
            color = if (chosen) Color.White else Color.White.copy(alpha = UNCHOSEN_ALPHA),
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun CameraIcon(icon: Int, @StringRes label: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(icon), contentDescription = stringResource(label), tint = Color.White)
    }
}
