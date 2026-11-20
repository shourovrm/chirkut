package app.chirkut.ui.call

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable

/** Which of the permissions a call needs the person gave. */
class CallPermissions(val microphone: Boolean, val camera: Boolean)

/**
 * Asks for what a call needs and then calls [onResult]. The returned function starts the
 * asking; its argument is true for a video call, which also needs the camera.
 */
@Composable
fun rememberCallPermissions(onResult: (CallPermissions) -> Unit): (Boolean) -> Unit {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        val microphone = granted[Manifest.permission.RECORD_AUDIO] == true
        onResult(CallPermissions(microphone, granted[Manifest.permission.CAMERA] == true))
    }
    return { video -> launcher.launch(permissionsFor(video)) }
}

private fun permissionsFor(video: Boolean): Array<String> {
    val voice = arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
    return if (video) voice + Manifest.permission.CAMERA else voice
}
