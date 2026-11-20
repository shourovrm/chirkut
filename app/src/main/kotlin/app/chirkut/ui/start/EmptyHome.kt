package app.chirkut.ui.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.call.Watermark
import app.chirkut.ui.theme.Spacing
import app.chirkut.ui.theme.StartCallsSizes

/** The content of the Chats tab for a person who has no community yet. */
@Composable
fun EmptyHome(
    onJoin: () -> Unit,
    onStart: () -> Unit,
    onHowItWorks: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(Spacing.dp16),
        verticalArrangement = Arrangement.spacedBy(Spacing.dp8),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        Watermark(
            modifier = Modifier.size(StartCallsSizes.emptyHomeLogo),
            ground = MaterialTheme.colorScheme.surface
        )
        Text(
            text = stringResource(R.string.empty_home_title),
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(Modifier.weight(1f))
        StartButton(label = R.string.action_join_community, onClick = onJoin)
        FilledTonalButton(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium
        ) {
            Text(stringResource(R.string.start_action_start))
        }
        TextButton(onClick = onHowItWorks) {
            Text(stringResource(R.string.start_action_how_it_works))
        }
    }
}
