package app.chirkut.ui.call

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.ui.theme.Spacing
import app.chirkut.ui.theme.callColors

/** The top of a running call: the way back to the chats, whom the call is with, the camera. */
@Composable
fun CallHeader(party: CallParty, status: CallStatus, actions: CallActions) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LeaveScreenButton(actions.onLeaveScreen)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = party.name,
                style = MaterialTheme.typography.titleLarge,
                color = callColors().content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = callStateLine(status),
                style = MaterialTheme.typography.bodyMedium,
                color = callColors().contentVariant
            )
        }
        actions.onSwitchCamera?.let { SwitchCameraButton(it) }
    }
}

/** Goes back to the chats while the call goes on. */
@Composable
fun LeaveScreenButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.ic_expand_more),
            contentDescription = stringResource(R.string.call_back_to_chats),
            tint = callColors().content
        )
    }
}

@Composable
fun SwitchCameraButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.ic_cameraswitch),
            contentDescription = stringResource(R.string.call_switch_camera),
            tint = callColors().content
        )
    }
}
