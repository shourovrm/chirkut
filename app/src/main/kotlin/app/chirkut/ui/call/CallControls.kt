package app.chirkut.ui.call

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import app.chirkut.R
import app.chirkut.ui.theme.EndCallColor
import app.chirkut.ui.theme.Spacing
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
 * The controls of a running call. For a person who may end the call for everyone, End first
 * puts the choice between that and leaving in the place of the controls.
 */
@Composable
fun CallControls(videoOn: Boolean, status: CallStatus, actions: CallActions) {
    val endForEveryone = actions.onEndForEveryone
    if (endForEveryone == null) {
        ControlRow(videoOn, status, actions)
        return
    }
    var choosing by remember { mutableStateOf(false) }
    if (choosing) {
        EndChoice(actions.onEnd, endForEveryone, onCancel = { choosing = false })
    } else {
        ControlRow(videoOn, status, actions.copy(onEnd = { choosing = true }))
    }
}

@Composable
private fun EndChoice(onLeave: () -> Unit, onEndForEveryone: () -> Unit, onCancel: () -> Unit) {
    BackHandler(onBack = onCancel)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)) {
            val leaveColors = ButtonDefaults.buttonColors(
                containerColor = callColors().content.copy(alpha = RESTING_ALPHA),
                contentColor = callColors().content
            )
            ChoiceButton(R.string.call_leave, leaveColors, onLeave)
            val endColors = ButtonDefaults.buttonColors(EndCallColor, Color.White)
            ChoiceButton(R.string.call_end_for_everyone, endColors, onEndForEveryone)
        }
        TextButton(onClick = onCancel) {
            Text(stringResource(R.string.call_cancel), color = callColors().content)
        }
    }
}

@Composable
private fun RowScope.ChoiceButton(
    @StringRes label: Int,
    colors: ButtonColors,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.weight(1f).heightIn(min = StartCallsSizes.callButton),
        shape = MaterialTheme.shapes.large,
        colors = colors
    ) {
        Text(stringResource(label), textAlign = TextAlign.Center)
    }
}

/**
 * Mute, Speaker, Video, Add and End in one row. The switches start from [status] and follow
 * it when it changes, and answer a tap at once.
 */
@Composable
private fun ControlRow(videoOn: Boolean, status: CallStatus, actions: CallActions) {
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
            onClick = actions.onAdd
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
    LabelledControl(look.label, onClick = { onChange(!checked) }) {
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

@Composable
private fun ActionControl(look: ControlLook, colors: IconButtonColors, onClick: () -> Unit) {
    LabelledControl(look.label, onClick) {
        FilledIconButton(
            onClick = onClick,
            modifier = Modifier.size(StartCallsSizes.callButton),
            shape = MaterialTheme.shapes.large,
            colors = colors
        ) {
            Icon(painter = painterResource(look.icon), contentDescription = null)
        }
    }
}

// People tap the word as well as the button above it, so both do the same.
@Composable
private fun LabelledControl(
    @StringRes label: Int,
    onClick: () -> Unit,
    button: @Composable () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        button()
        Text(
            text = stringResource(label),
            modifier = Modifier.clickable(onClick = onClick),
            style = MaterialTheme.typography.labelMedium,
            color = callColors().contentVariant
        )
    }
}
