package app.chirkut.ui.call

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.Spacing
import app.chirkut.ui.theme.StartCallsSizes
import app.chirkut.ui.theme.callColors

/** A video call: their picture full-screen, ours in the corner, and a block until they show. */
@Composable
fun VideoCallScreen(party: CallParty, status: CallStatus, actions: CallActions) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        status.feeds?.let { VideoView(it.remote, Modifier.fillMaxSize()) }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(Spacing.dp16)
        ) {
            VideoHeader(party, status, actions)
            Spacer(Modifier.weight(1f))
            val ownCamera = status.feeds?.local?.track != null
            CallControls(videoOn = ownCamera, status = status, actions = actions)
        }
    }
}

@Composable
private fun VideoHeader(party: CallParty, status: CallStatus, actions: CallActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = party.name,
                style = MaterialTheme.typography.titleLarge,
                color = callColors().content
            )
            Text(
                text = callStateLine(status),
                style = MaterialTheme.typography.bodyLarge,
                color = callColors().contentVariant
            )
        }
        IconButton(onClick = actions.onSwitchCamera) {
            Icon(
                painter = painterResource(R.drawable.ic_cameraswitch),
                contentDescription = stringResource(R.string.call_switch_camera),
                tint = callColors().content
            )
        }
        // Our own picture shows only while our camera sends one.
        val local = status.feeds?.local?.takeIf { it.track != null }
        if (local != null) {
            Box(
                modifier = Modifier
                    .size(StartCallsSizes.selfViewWidth, StartCallsSizes.selfViewHeight)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            ) {
                VideoView(local, Modifier.fillMaxSize())
            }
        }
    }
}
