package app.chirkut.ui.call

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.call.AudioRoute
import app.chirkut.call.CallSound
import app.chirkut.ui.theme.Spacing

/** Speaker is a switch. With a headset connected there are more places, so a list opens. */
@Composable
internal fun RowScope.SoundControl(sound: CallSound, onPick: (AudioRoute) -> Unit) {
    if (sound.headsets.isEmpty()) {
        val speakerOn = sound.route == AudioRoute.Speaker
        ToggleControl(routeLook(AudioRoute.Speaker), speakerOn) { on ->
            onPick(if (on) AudioRoute.Speaker else AudioRoute.Earpiece)
        }
        return
    }
    var choosing by remember { mutableStateOf(false) }
    val look = ControlLook(routeLook(sound.route).icon, R.string.call_sound)
    ActionControl(look, onClick = { choosing = true })
    if (choosing) {
        SoundSheet(sound, onDismiss = { choosing = false }) {
            onPick(it)
            choosing = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SoundSheet(sound: CallSound, onDismiss: () -> Unit, onPick: (AudioRoute) -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = stringResource(R.string.call_sound),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = Spacing.dp16)
        )
        for (route in sound.headsets + AudioRoute.Speaker + AudioRoute.Earpiece) {
            RouteRow(routeLook(route), chosen = route == sound.route) { onPick(route) }
        }
    }
}

@Composable
private fun RouteRow(look: ControlLook, chosen: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(look.label)) },
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { Icon(painterResource(look.icon), contentDescription = null) },
        trailingContent = {
            if (chosen) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = stringResource(R.string.call_sound_chosen),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

private fun routeLook(route: AudioRoute) = when (route) {
    AudioRoute.Wired -> ControlLook(R.drawable.ic_headphones, R.string.call_sound_wired)
    AudioRoute.Bluetooth -> ControlLook(R.drawable.ic_bluetooth, R.string.call_sound_bluetooth)
    AudioRoute.Speaker -> ControlLook(R.drawable.ic_volume_up, R.string.call_speaker)
    AudioRoute.Earpiece -> ControlLook(R.drawable.ic_phone_in_talk, R.string.call_sound_phone)
}
