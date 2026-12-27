package app.chirkut.ui.call

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.call.CallCenter
import app.chirkut.call.CurrentCall
import app.chirkut.call.personToName
import app.chirkut.ui.theme.Spacing

/** Who the call is with, and the line under the name. */
private class BarText(val name: String, val line: String)

/** Names the call the phone is busy with and leads back to it. Shows nothing without a call. */
@Composable
fun CallBar(onReturn: () -> Unit) {
    val center = LocalCallCenter.current ?: return
    val call by center.current.collectAsState()
    when (val shown = call) {
        null -> Unit
        is CurrentCall.Ringing -> RingingBar(center, shown, onReturn)
        is CurrentCall.InCall -> RunningCallBar(shown, onReturn)
    }
}

// Answering goes on to the call screen, which also shows the call still ringing when the
// microphone was not allowed.
@Composable
private fun RingingBar(center: CallCenter, ringing: CurrentCall.Ringing, onReturn: () -> Unit) {
    val askPermissions = rememberCallPermissions { granted ->
        if (granted.microphone) center.answer(cameraAllowed = granted.camera)
        onReturn()
    }
    BarContent(BarText(ringing.party.name, incomingLine(ringing.video)), onReturn) {
        BarButton(R.string.call_decline, onClick = { center.decline() })
        BarButton(R.string.call_answer, onClick = { askPermissions(ringing.video) })
    }
}

@Composable
private fun BarButton(@StringRes label: Int, onClick: () -> Unit) {
    val colors = ButtonDefaults.textButtonColors(
        contentColor = MaterialTheme.colorScheme.onPrimary
    )
    TextButton(onClick = onClick, colors = colors) { Text(stringResource(label)) }
}

@Composable
private fun RunningCallBar(call: CurrentCall.InCall, onReturn: () -> Unit) {
    val state by call.engine.state.collectAsState()
    val named = personToName(state.others, call.party.key) ?: call.party
    val line = callStateLine(state.toStatus(call.engine.lowData))
    BarContent(BarText(named.name, line), onReturn) {
        Text(
            text = stringResource(R.string.call_return),
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun BarContent(
    text: BarText,
    onReturn: () -> Unit,
    actions: @Composable RowScope.() -> Unit
) {
    Surface(
        onClick = onReturn,
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.dp16, vertical = Spacing.dp8),
            horizontalArrangement = Arrangement.spacedBy(Spacing.dp16),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(R.drawable.ic_call_filled), contentDescription = null)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = text.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(text.line, style = MaterialTheme.typography.bodyMedium)
            }
            actions()
        }
    }
}
