package app.chirkut.ui.start


import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import app.chirkut.R
import app.chirkut.ui.call.Watermark
import app.chirkut.ui.theme.Spacing
import app.chirkut.ui.theme.StartCallsSizes

/**
 * The content of the Chats tab for a person who joined [communityName] and waits for an
 * admin. Show it while the community's standing is Waiting.
 */
@Composable
fun WaitingHome(communityName: String, modifier: Modifier = Modifier) {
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
        Text(communityName, style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.waiting_for_approval),
            style = MaterialTheme.typography.bodyLarge
        )
        Text(
            text = stringResource(R.string.phone_waiting_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.weight(1f))
    }
}
