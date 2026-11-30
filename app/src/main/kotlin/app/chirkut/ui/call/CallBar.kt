package app.chirkut.ui.call

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.call.CurrentCall
import app.chirkut.call.personToName
import app.chirkut.ui.theme.Spacing

/** Names the call the phone is busy with and leads back to it. Shows nothing without a call. */
@Composable
fun CallBar(onReturn: () -> Unit) {
    val center = LocalCallCenter.current ?: return
    val call by center.current.collectAsState()
    when (val shown = call) {
        null -> Unit
        is CurrentCall.Ringing -> BarContent(shown.party.name, incomingLine(shown.video), onReturn)
        is CurrentCall.InCall -> RunningCallBar(shown, onReturn)
    }
}

@Composable
private fun RunningCallBar(call: CurrentCall.InCall, onReturn: () -> Unit) {
    val state by call.engine.state.collectAsState()
    val named = personToName(state.others, call.party.key) ?: call.party
    BarContent(named.name, callStateLine(state.toStatus(call.engine.lowData)), onReturn)
}

@Composable
private fun BarContent(name: String, line: String, onReturn: () -> Unit) {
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
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(line, style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                text = stringResource(R.string.call_return),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
