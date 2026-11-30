package app.chirkut.ui.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.ui.theme.Spacing
import app.chirkut.update.UpdateStep

/** Offers a new version and follows its download. Shows nothing without one, or in a call. */
@Composable
fun UpdateBar() {
    val updates = appUpdates()
    val state by updates.state.collectAsState()
    val shown = state.step.offered || state.step == UpdateStep.Downloading
    if (!shown || isInCall()) return
    Surface(
        onClick = updates::proceed,
        enabled = state.step.offered,
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Row(
            modifier = Modifier.padding(Spacing.dp16),
            horizontalArrangement = Arrangement.spacedBy(Spacing.dp16),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = updateLine(state).orEmpty(),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium
            )
            if (state.step.offered) {
                Text(
                    text = stringResource(updateAction(state.step)),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
