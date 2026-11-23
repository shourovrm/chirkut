package app.chirkut.ui.call

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.call.CallPhase
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.components.PersonAvatar
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing
import app.chirkut.ui.theme.callColors

/** A voice call in progress: the person on the watermark, the controls at the bottom. */
@Composable
fun CallScreen(party: CallParty, status: CallStatus, actions: CallActions) {
    CallGround {
        CallIdentity(party, stateLine = callStateLine(status))
        Spacer(Modifier.weight(1f))
        CallControls(videoOn = false, status = status, actions = actions)
    }
}

/** The line under the name: how the call stands, or the running time once it is connected. */
@Composable
fun callStateLine(status: CallStatus): String = when (status.phase) {
    CallPhase.Ringing -> stringResource(R.string.call_state_calling)
    CallPhase.Connecting -> stringResource(R.string.call_state_connecting)
    CallPhase.Reconnecting -> stringResource(R.string.call_state_reconnecting)
    CallPhase.Connected, CallPhase.Ended -> if (status.lowData) {
        stringResource(R.string.call_state_low_data, status.elapsed)
    } else {
        status.elapsed
    }
}

/** A call coming in, which the person can decline or answer. */
@Composable
fun IncomingCallScreen(party: CallParty, video: Boolean, actions: IncomingActions) {
    val kind = if (video) R.string.action_video_call else R.string.call_voice
    CallGround {
        CallIdentity(party, stateLine = stringResource(kind))
        Spacer(Modifier.weight(1f))
        IncomingControls(actions)
    }
}

@Composable
private fun CallGround(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(callColors().ground)
            .safeDrawingPadding()
            .padding(Spacing.dp16),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}

@Composable
private fun CallIdentity(party: CallParty, stateLine: String) {
    Watermark(modifier = Modifier.fillMaxWidth()) {
        PersonAvatar(party.memberKey, Sizes.largeAvatar) {
            Avatar(party.initials, party.colorIndex, Sizes.largeAvatar)
        }
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.dp8),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = party.name,
            style = MaterialTheme.typography.headlineMedium,
            color = callColors().content
        )
        Text(
            text = stateLine,
            style = MaterialTheme.typography.bodyLarge,
            color = callColors().contentVariant
        )
    }
}
