package app.chirkut.ui.call

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.call.CallPhase
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.components.PersonAvatar
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing
import app.chirkut.ui.theme.callColors

/**
 * A voice call in progress: the person on the watermark, the controls at the bottom. With
 * more than one other person, everyone in the call is shown instead.
 */
@Composable
fun CallScreen(party: CallParty, status: CallStatus, actions: CallActions) {
    if (status.people.size > 1) {
        GroupCallScreen(party, status, actions)
        return
    }
    CallGround {
        Box(modifier = Modifier.weight(1f)) {
            CallIdentity(party, stateLine = callStateLine(status))
            LeaveScreenButton(actions.onLeaveScreen)
        }
        CallControls(videoOn = false, status = status, actions = actions)
    }
}

/**
 * The line under the name: how the call stands, or the running time once it is connected,
 * and with more than one other person how many are in the call.
 */
@Composable
fun callStateLine(status: CallStatus): String {
    val line = callPhaseLine(status)
    if (status.people.size < 2) return line
    val count = status.people.size + 1
    return pluralStringResource(R.plurals.call_people_count, count, line, count)
}

@Composable
private fun callPhaseLine(status: CallStatus): String = when (status.phase) {
    CallPhase.Calling -> stringResource(R.string.call_state_calling)
    CallPhase.Ringing -> stringResource(R.string.call_state_ringing)
    CallPhase.Connecting -> stringResource(R.string.call_state_connecting)
    CallPhase.Reconnecting -> stringResource(R.string.call_state_reconnecting)
    CallPhase.Ended -> stringResource(R.string.call_state_ended)
    CallPhase.Connected -> if (status.lowData) {
        stringResource(R.string.call_state_low_data, status.elapsed)
    } else {
        status.elapsed
    }
}

/** The line under the caller's name: the kind of call, and who else is in it already. */
@Composable
fun incomingLine(video: Boolean, others: List<String> = emptyList()): String {
    val kind = stringResource(if (video) R.string.action_video_call else R.string.call_voice)
    if (others.isEmpty()) return kind
    return stringResource(R.string.call_with, kind, others.joinToString(", "))
}

/** A call coming in, which the person can decline or answer. [line] is [incomingLine]. */
@Composable
fun IncomingCallScreen(party: CallParty, line: String, actions: IncomingActions) {
    CallGround {
        CallIdentity(party, stateLine = line, Modifier.weight(1f))
        IncomingControls(actions)
    }
}

@Composable
internal fun CallGround(content: @Composable ColumnScope.() -> Unit) {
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

/** The photo in the watermark, which gives way on a low screen, with the name and line below. */
@Composable
internal fun CallIdentity(party: CallParty, stateLine: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.dp8),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Watermark(modifier = Modifier.weight(1f, fill = false)) {
            PersonAvatar(party.memberKey, Sizes.largeAvatar) {
                Avatar(party.initials, party.colorIndex, Sizes.largeAvatar)
            }
        }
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
