package app.chirkut.ui.call

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.call.CallCenter
import app.chirkut.call.FinishedCall
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.components.PersonAvatar
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing
import app.chirkut.ui.theme.StartCallsSizes

/** After a call, offers to call the same person again. It lies over the page shown before. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AfterCallSheet(center: CallCenter) {
    val finished by center.finished.collectAsState()
    val call = finished ?: return
    val close = { center.finished.value = null }
    val askPermissions = rememberCallPermissions { granted ->
        if (granted.microphone) {
            close()
            center.startCall(listOf(call.party.key), granted.camera, call.services)
        }
    }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = close, sheetState = sheet) {
        FinishedCallLine(call)
        // While the sheet slides in, these buttons pass the place of End call, where a second
        // tap on End would call the person again.
        CallAgainButtons { video -> if (!sheet.isAnimationRunning) askPermissions(video) }
        CloseButton(close)
    }
}

@Composable
private fun FinishedCallLine(call: FinishedCall) {
    val party = call.party.toParty()
    ListItem(
        headlineContent = { Text(party.name, style = MaterialTheme.typography.titleMedium) },
        supportingContent = {
            Text(stringResource(R.string.call_ended_after, formatElapsed(call.seconds)))
        },
        leadingContent = {
            PersonAvatar(party.memberKey, Sizes.profileRowAvatar) {
                Avatar(party.initials, party.colorIndex, Sizes.profileRowAvatar)
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

@Composable
private fun CallAgainButtons(onCall: (video: Boolean) -> Unit) {
    val colors = ButtonDefaults.filledTonalButtonColors()
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.dp16),
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        Box(modifier = Modifier.weight(1f)) {
            val look = ControlLook(R.drawable.ic_call, R.string.call_voice)
            WideCallButton(look, colors) { onCall(false) }
        }
        Box(modifier = Modifier.weight(1f)) {
            val look = ControlLook(R.drawable.ic_videocam, R.string.action_video_call)
            WideCallButton(look, colors) { onCall(true) }
        }
    }
}

// As high as End call and in its place, so that a second tap on End only closes the sheet.
@Composable
private fun CloseButton(onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.dp16)
            .height(StartCallsSizes.callButtonHeight),
        shape = MaterialTheme.shapes.large
    ) {
        Text(stringResource(R.string.call_close), style = MaterialTheme.typography.titleMedium)
    }
}
