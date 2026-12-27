package app.chirkut.ui.call

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import app.chirkut.R
import app.chirkut.ui.theme.Spacing
import app.chirkut.ui.theme.StartCallsSizes
import app.chirkut.ui.theme.callColors

/**
 * The controls of a running call. For a person who may end the call for everyone, End first
 * puts the choice between that and leaving in the place of the controls.
 */
@Composable
fun CallControls(videoOn: Boolean, status: CallStatus, actions: CallActions) {
    val endForEveryone = actions.onEndForEveryone
    if (endForEveryone == null) {
        ControlDeck(videoOn, status, actions)
        return
    }
    var choosing by remember { mutableStateOf(false) }
    if (choosing) {
        EndChoice(actions.onEnd, endForEveryone, onCancel = { choosing = false })
    } else {
        ControlDeck(videoOn, status, actions.copy(onEnd = { choosing = true }))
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
            ChoiceButton(R.string.call_leave, quietCallColors(), onLeave)
            ChoiceButton(R.string.call_end_for_everyone, endCallColors(), onEndForEveryone)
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
        modifier = Modifier.weight(1f).heightIn(min = StartCallsSizes.callButtonHeight),
        shape = MaterialTheme.shapes.large,
        colors = colors
    ) {
        Text(stringResource(label), textAlign = TextAlign.Center)
    }
}

// End has a line of its own, so that nobody hits it when reaching for another control.
@Composable
private fun ControlDeck(videoOn: Boolean, status: CallStatus, actions: CallActions) {
    val othersGoOn = status.people.size > 1 && actions.onEndForEveryone == null
    val endLabel = if (othersGoOn) R.string.call_leave else R.string.call_end_call
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.dp16)) {
        SwitchRow(videoOn, status.switches, actions)
        WideCallButton(
            look = ControlLook(R.drawable.ic_call_end, endLabel),
            colors = endCallColors(),
            onClick = actions.onEnd
        )
    }
}

// The switches start from [switches] and follow them when they change, and answer a tap at once.
@Composable
private fun SwitchRow(videoOn: Boolean, switches: CallSwitches, actions: CallActions) {
    var muted by remember(switches.muted) { mutableStateOf(switches.muted) }
    var speaker by remember(switches.speaker) { mutableStateOf(switches.speaker) }
    Row(modifier = Modifier.fillMaxWidth()) {
        ToggleControl(microphoneLook(muted), muted) {
            muted = it
            actions.onMute(it)
        }
        val speakerLook = ControlLook(R.drawable.ic_volume_up, R.string.call_speaker)
        ToggleControl(speakerLook, speaker) {
            speaker = it
            actions.onSpeaker(it)
        }
        ToggleControl(videoLook(videoOn), videoOn) { actions.onVideo() }
        val addLook = ControlLook(R.drawable.ic_person_add, R.string.call_add)
        ActionControl(addLook, actions.onAdd)
    }
}

private fun microphoneLook(muted: Boolean): ControlLook {
    if (muted) return ControlLook(R.drawable.ic_mic_off, R.string.call_muted)
    return ControlLook(R.drawable.ic_mic, R.string.call_mute)
}

// A camera that is off shows crossed out, like a muted microphone.
private fun videoLook(on: Boolean): ControlLook {
    val icon = if (on) R.drawable.ic_videocam else R.drawable.ic_videocam_off
    return ControlLook(icon, R.string.call_video)
}
