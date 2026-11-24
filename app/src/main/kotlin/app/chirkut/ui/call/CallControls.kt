package app.chirkut.ui.call

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.EndCallColor
import app.chirkut.ui.theme.StartCallsSizes
import app.chirkut.ui.theme.callColors

// How much of the text colour tints a control that is off.
private const val RESTING_ALPHA = 0.16f

private data class ControlLook(@DrawableRes val icon: Int, @StringRes val label: Int)

// A camera that is off shows crossed out, like a muted microphone.
private fun videoLook(on: Boolean): ControlLook {
    val icon = if (on) R.drawable.ic_videocam else R.drawable.ic_videocam_off
    return ControlLook(icon, R.string.call_video)
}

/**
 * Mute, Speaker, Video, Add and End in one row. Add is greyed out while the call is full. The
 * switches start from [status] and follow it when it changes, and answer a tap at once.
 */
@Composable
fun CallControls(videoOn: Boolean, status: CallStatus, actions: CallActions) {
    var muted by remember(status.switches.muted) { mutableStateOf(status.switches.muted) }
    var speaker by remember(status.switches.speaker) { mutableStateOf(status.switches.speaker) }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        val micIcon = if (muted) R.drawable.ic_mic_off else R.drawable.ic_mic
        ToggleControl(ControlLook(micIcon, R.string.call_mute), muted) {
            muted = it
            actions.onMute(it)
        }
        val speakerLook = ControlLook(R.drawable.ic_volume_up, R.string.call_speaker)
        ToggleControl(speakerLook, speaker) {
            speaker = it
            actions.onSpeaker(it)
        }
        ToggleControl(videoLook(videoOn), videoOn) { actions.onVideo() }
        val addColors = IconButtonDefaults.filledIconButtonColors(
            containerColor = callColors().content.copy(alpha = RESTING_ALPHA),
            contentColor = callColors().content
        )
        ActionControl(
            look = ControlLook(R.drawable.ic_add_call, R.string.call_add),
            colors = addColors,
            onClick = actions.onAdd.takeIf { status.roomForMore }
        )
        EndControl(label = R.string.call_end, onClick = actions.onEnd)
    }
}

/** Decline, the camera switch of a video call, and Answer in one row. */
@Composable
fun IncomingControls(actions: IncomingActions) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        EndControl(label = R.string.call_decline, onClick = actions.onDecline)
        actions.camera?.let { camera ->
            ToggleControl(videoLook(camera.on), camera.on, camera.onChange)
        }
        val answerColors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
        ActionControl(
            look = ControlLook(R.drawable.ic_call, R.string.call_answer),
            colors = answerColors,
            onClick = actions.onAnswer
        )
    }
}

@Composable
private fun EndControl(@StringRes label: Int, onClick: () -> Unit) {
    val colors = IconButtonDefaults.filledIconButtonColors(
        containerColor = EndCallColor,
        contentColor = Color.White
    )
    ActionControl(ControlLook(R.drawable.ic_call_end, label), colors, onClick)
}

@Composable
private fun ToggleControl(look: ControlLook, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = IconButtonDefaults.filledIconToggleButtonColors(
        containerColor = callColors().content.copy(alpha = RESTING_ALPHA),
        contentColor = callColors().content,
        checkedContainerColor = MaterialTheme.colorScheme.primary,
        checkedContentColor = MaterialTheme.colorScheme.onPrimary
    )
    LabelledControl(look.label) {
        FilledIconToggleButton(
            checked = checked,
            onCheckedChange = onChange,
            modifier = Modifier.size(StartCallsSizes.callButton),
            shape = MaterialTheme.shapes.large,
            colors = colors
        ) {
            Icon(painter = painterResource(look.icon), contentDescription = null)
        }
    }
}

// Without [onClick] the control shows greyed out.
@Composable
private fun ActionControl(look: ControlLook, colors: IconButtonColors, onClick: (() -> Unit)?) {
    LabelledControl(look.label) {
        FilledIconButton(
            onClick = onClick ?: {},
            enabled = onClick != null,
            modifier = Modifier.size(StartCallsSizes.callButton),
            shape = MaterialTheme.shapes.large,
            colors = colors
        ) {
            Icon(painter = painterResource(look.icon), contentDescription = null)
        }
    }
}

@Composable
private fun LabelledControl(@StringRes label: Int, button: @Composable () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        button()
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.labelMedium,
            color = callColors().contentVariant
        )
    }
}
