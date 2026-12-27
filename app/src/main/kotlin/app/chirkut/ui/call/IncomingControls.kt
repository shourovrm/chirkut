package app.chirkut.ui.call

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.Spacing

/** Decline and Answer side by side, with the reply and the camera choice above them. */
@Composable
fun IncomingControls(actions: IncomingActions) {
    val camera = actions.camera
    val answerIcon = if (camera == null) R.drawable.ic_call else R.drawable.ic_videocam
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.dp24)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)) {
            actions.onReply?.let { ReplyChoice(it) }
            if (camera != null) CameraChoice(camera)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.dp16)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                val look = ControlLook(R.drawable.ic_call_end, R.string.call_decline)
                WideCallButton(look, endCallColors(), actions.onDecline)
            }
            Box(modifier = Modifier.weight(1f)) {
                val look = ControlLook(answerIcon, R.string.call_answer)
                WideCallButton(look, ButtonDefaults.buttonColors(), actions.onAnswer)
            }
        }
    }
}

@Composable
private fun CameraChoice(camera: IncomingCamera) {
    val look = if (camera.on) {
        ControlLook(R.drawable.ic_videocam_off, R.string.call_turn_camera_off)
    } else {
        ControlLook(R.drawable.ic_videocam, R.string.call_turn_camera_on)
    }
    QuietButton(look, onClick = { camera.onChange(!camera.on) })
}

@Composable
private fun ReplyChoice(onReply: (String) -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    val look = ControlLook(R.drawable.ic_chat, R.string.call_reply)
    QuietButton(look, onClick = { choosing = true })
    if (choosing) ReplySheet(onReply, onDismiss = { choosing = false })
}

@Composable
private fun QuietButton(look: ControlLook, onClick: () -> Unit) {
    Button(onClick = onClick, shape = MaterialTheme.shapes.medium, colors = quietCallColors()) {
        Icon(
            painter = painterResource(look.icon),
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.IconSize)
        )
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
        Text(stringResource(look.label))
    }
}
