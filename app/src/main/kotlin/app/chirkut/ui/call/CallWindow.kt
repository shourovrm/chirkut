package app.chirkut.ui.call

import android.app.PictureInPictureParams
import android.os.Build
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer

// Upright, as a phone's picture is.
private const val WINDOW_WIDTH = 9
private const val WINDOW_HEIGHT = 16
private val windowShape = Rational(WINDOW_WIDTH, WINDOW_HEIGHT)

/**
 * Lets the call go on in Android's small window (picture-in-picture) when the person leaves
 * the app while [video] is true. Returns whether the call is in that window now.
 */
@Composable
fun rememberCallWindow(video: Boolean): Boolean {
    val activity = LocalActivity.current as? ComponentActivity ?: return false
    var small by remember { mutableStateOf(activity.isInPictureInPictureMode) }
    DisposableEffect(activity) {
        val listener = Consumer<PictureInPictureModeChangedInfo> {
            small = it.isInPictureInPictureMode
        }
        activity.addOnPictureInPictureModeChangedListener(listener)
        onDispose {
            activity.removeOnPictureInPictureModeChangedListener(listener)
            // The call is over: the window closes instead of showing the rest of the app.
            val over = activity.isInPictureInPictureMode && !activity.isChangingConfigurations
            if (over) activity.moveTaskToBack(true)
        }
    }
    if (video) ShrinkOnLeaving(activity)
    return small
}

// From Android 12 the system shrinks the app itself. Before that the app asks as it is left.
@Composable
private fun ShrinkOnLeaving(activity: ComponentActivity) {
    DisposableEffect(activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            activity.setPictureInPictureParams(autoEnter(true))
            onDispose { activity.setPictureInPictureParams(autoEnter(false)) }
        } else {
            val params = PictureInPictureParams.Builder().setAspectRatio(windowShape).build()
            val onLeave = Runnable { activity.enterPictureInPictureMode(params) }
            activity.addOnUserLeaveHintListener(onLeave)
            onDispose { activity.removeOnUserLeaveHintListener(onLeave) }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private fun autoEnter(enabled: Boolean) = PictureInPictureParams.Builder()
    .setAspectRatio(windowShape)
    .setAutoEnterEnabled(enabled)
    .build()
