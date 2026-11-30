package app.chirkut.appearance

import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.chirkut.R
import app.chirkut.settings.AppSettings
import app.chirkut.ui.theme.Spacing
import app.chirkut.ui.theme.WelcomeLogoSize

private const val NOT_LEFT = -1L

/**
 * Covers the app with the locked screen when App lock is on and the app starts, or comes
 * back after the Lock after time. [settings] must be the settings read from storage, not the
 * defaults, because the first value decides whether the app starts locked.
 */
@Composable
fun LockGate(settings: AppSettings, content: @Composable () -> Unit) {
    var locked by rememberSaveable { mutableStateOf(settings.appLock) }
    LockWhenAway(settings, onLock = { locked = true })
    Box {
        // The app stays composed underneath, so unlocking returns to the same place.
        Box(if (locked) Modifier.clearAndSetSemantics {} else Modifier) { content() }
        if (locked) LockedScreen(onUnlocked = { locked = false })
    }
}

/** Times how long the app is away. Leaving again before it is back keeps the first time. */
private class Absence(private val leftAt: MutableLongState) {
    fun begin() {
        if (leftAt.longValue == NOT_LEFT) leftAt.longValue = SystemClock.elapsedRealtime()
    }

    /** Ends the absence, if there is one. Returns whether it was long enough to lock the app. */
    fun endsLocked(settings: AppSettings): Boolean {
        if (leftAt.longValue == NOT_LEFT) return false
        val away = Away(settings.appLock, SystemClock.elapsedRealtime() - leftAt.longValue)
        leftAt.longValue = NOT_LEFT
        return shouldLock(away, settings.lockAfter)
    }
}

@Composable
private fun LockWhenAway(settings: AppSettings, onLock: () -> Unit) {
    val activity = LocalContext.current.findActivity() as ComponentActivity
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentSettings by rememberUpdatedState(settings)
    val currentOnLock by rememberUpdatedState(onLock)
    // Saved with the screen state, so the time survives the system ending the app's process.
    val leftAt = rememberSaveable { mutableLongStateOf(NOT_LEFT) }
    val absence = remember { Absence(leftAt) }
    DisposableEffect(lifecycle) {
        fun comeBack() {
            if (activity.isInPictureInPictureMode) return
            if (absence.endsLocked(currentSettings)) currentOnLock()
        }
        val observer = LifecycleEventObserver { _, event ->
            val leaving = event == Lifecycle.Event.ON_STOP && !activity.isChangingConfigurations
            if (leaving) absence.begin()
            if (event == Lifecycle.Event.ON_START) comeBack()
        }
        // The small window of a call counts as away. Closing it stops the app first, so that
        // is not coming back.
        val onWindow = Consumer<PictureInPictureModeChangedInfo> { change ->
            val started = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            if (change.isInPictureInPictureMode) absence.begin()
            if (started) comeBack()
        }
        lifecycle.addObserver(observer)
        activity.addOnPictureInPictureModeChangedListener(onWindow)
        onDispose {
            lifecycle.removeObserver(observer)
            activity.removeOnPictureInPictureModeChangedListener(onWindow)
        }
    }
}

@Composable
private fun LockedScreen(onUnlocked: () -> Unit) {
    val unlock = rememberUnlock(onUnlocked)
    val activity = LocalContext.current.findActivity()
    // Back leaves the app instead of reaching the screens underneath.
    BackHandler { activity.finish() }
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(Spacing.dp24),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(WelcomeLogoSize)
            )
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge
            )
            Spacer(Modifier.weight(1f))
            Button(
                onClick = unlock,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(stringResource(R.string.phone_unlock))
            }
        }
    }
}
