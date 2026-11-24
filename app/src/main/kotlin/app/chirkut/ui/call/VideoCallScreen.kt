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

// From this many others on, our own picture takes a place in the grid instead of the corner.
private const val GRID_FROM = 3

/**
 * A video call: with one other person their picture fills the screen and ours sits in the
 * corner; with more, everyone's picture has a tile of its own.
 */
@Composable
fun VideoCallScreen(party: CallParty, status: CallStatus, actions: CallActions) {
    val alone = status.people.size < 2
    val grid = status.people.size >= GRID_FROM
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        val theirs = status.people.firstOrNull()?.feed
        if (alone && theirs != null) VideoView(theirs, Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(Spacing.dp16)
        ) {
            VideoHeader(party, status, actions)
            if (alone) {
                Spacer(Modifier.weight(1f))
            } else {
                VideoTiles(
                    people = status.people,
                    own = status.own?.takeIf { grid },
                    modifier = Modifier.weight(1f).padding(vertical = Spacing.dp8)
                )
            }
            val ownCamera = status.own?.track != null
            CallControls(videoOn = ownCamera, status = status, actions = actions)
        }
    }
}

@Composable
private fun VideoHeader(party: CallParty, status: CallStatus, actions: CallActions) {
    // Our own picture shows in the corner while our camera sends one, unless it has a tile.
    val corner = status.own?.takeIf { it.track != null && status.people.size < GRID_FROM }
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
        if (corner != null) {
            Box(
                modifier = Modifier
                    .size(StartCallsSizes.selfViewWidth, StartCallsSizes.selfViewHeight)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            ) {
                VideoView(corner, Modifier.fillMaxSize())
            }
        }
    }
}
